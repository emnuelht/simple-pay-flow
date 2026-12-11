package com.api.SimplePayFlow.Service;

import static com.api.SimplePayFlow.Service.BrCodeService.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.api.SimplePayFlow.Config.PixProperties;
import com.api.SimplePayFlow.Entity.Customer;
import com.api.SimplePayFlow.Entity.Payment;
import com.api.SimplePayFlow.Entity.PaymentItem;
import com.api.SimplePayFlow.Enum.Status;
import com.api.SimplePayFlow.Exception.BusinessException;
import com.api.SimplePayFlow.Exception.ConflictException;
import com.api.SimplePayFlow.Exception.NotFoundException;
import com.api.SimplePayFlow.Records.CustomerReq;
import com.api.SimplePayFlow.Records.PaymentItemReq;
import com.api.SimplePayFlow.Records.PaymentReq;
import com.api.SimplePayFlow.Repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    // Maior valor que cabe no campo 54 do BR Code (13 caracteres)
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    private final PaymentRepository paymentRepository;
    private final PixProperties pix;

    @Transactional
    public Payment create(PaymentReq req) {
        Payment payment = new Payment();

        for (PaymentItemReq itemReq : req.items()) {
            PaymentItem item = new PaymentItem();
            item.setName(itemReq.name());
            item.setUnitPrice(itemReq.unitPrice().setScale(2, RoundingMode.HALF_UP));
            item.setQuantity(itemReq.quantity());
            payment.addItem(item);
        }

        BigDecimal amount = payment.getItems().stream()
                .map(PaymentItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (amount.compareTo(MAX_AMOUNT) > 0)
            throw new BusinessException("Valor total excede o limite permitido");

        String txid = UUID.randomUUID().toString().replace("-", "").substring(0, TXID_MAX_LENGTH);

        String copyPaste = BrCodeService.builder()
                .pixKey(pix.key())
                .merchantName(pix.merchantName())
                .merchantCity(pix.merchantCity())
                .amount(amount.toPlainString())
                .txid(txid)
                .build();

        LocalDateTime now = LocalDateTime.now();

        payment.setTxid(txid);
        payment.setStatus(Status.PENDING);
        payment.setAmount(amount);
        payment.setDescription(req.description());
        payment.setExternalReference(req.externalReference());
        payment.setCustomer(toCustomer(req.customer()));
        payment.setCopyPaste(copyPaste);
        payment.setCreatedAt(now);
        payment.setExpiresAt(now.plus(pix.expiration()));

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment findByTxid(String txid) {
        Payment payment = paymentRepository.findByTxid(txid)
                .orElseThrow(() -> new NotFoundException("Pagamento não encontrado"));

        if (payment.getStatus() == Status.PENDING && payment.isExpired(LocalDateTime.now())) {
            payment.setStatus(Status.EXPIRED);
            paymentRepository.save(payment);
        }

        return payment;
    }

    @Transactional
    public Payment pay(String code) {
        // 1. O código é um BR Code bem formado?
        List<String> errors = BrCodeParser.validate(code);
        if (!errors.isEmpty())
            throw new BusinessException("Código Pix inválido", errors);

        Map<String, String> fields = BrCodeParser.parse(code);
        String txid = BrCodeParser.parse(fields.get(ADDITIONAL_DATA_FIELD_TEMPLATE)).get(REFERENCE_LABEL);
        String pixKey = BrCodeParser.parse(fields.get(MERCHANT_ACCOUNT_INFORMATION)).get(PIX_KEY);
        String amountText = fields.get(TRANSACTION_AMOUNT);

        // 2. O pagamento existe?
        Payment payment = paymentRepository.findByTxid(txid)
                .orElseThrow(() -> new NotFoundException("Pagamento não encontrado"));

        // 3. Ainda pode ser pago?
        if (payment.getStatus() == Status.PAID)
            throw new ConflictException("Pagamento já foi realizado");
        if (payment.getStatus() == Status.EXPIRED || payment.isExpired(LocalDateTime.now()))
            throw new ConflictException("Pagamento expirado");

        // 4. O dinheiro vai para quem deveria?
        if (!pix.key().equals(pixKey))
            throw new BusinessException("Chave Pix não confere");

        // 5. O valor é o mesmo do pagamento?
        if (amountText == null || new BigDecimal(amountText).compareTo(payment.getAmount()) != 0)
            throw new BusinessException("Valor não confere com o pagamento");

        payment.setStatus(Status.PAID);
        payment.setPaidAt(LocalDateTime.now());
        return paymentRepository.save(payment);
    }

    private Customer toCustomer(CustomerReq req) {
        if (req == null)
            return null;

        Customer customer = new Customer();
        customer.setName(req.name());
        customer.setEmail(req.email());
        customer.setCpf(req.cpf());
        return customer;
    }
}
