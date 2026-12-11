package com.api.SimplePayFlow.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.api.SimplePayFlow.Entity.Payment;
import com.api.SimplePayFlow.Records.PaymentReq;
import com.api.SimplePayFlow.Records.PaymentRes;
import com.api.SimplePayFlow.Service.PaymentService;
import com.api.SimplePayFlow.Service.QrCodeService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("${app.endpoint-default}/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final QrCodeService qrCodeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentRes create(@Valid @RequestBody PaymentReq req) {
        return toResponse(paymentService.create(req));
    }

    @GetMapping("/{txid}")
    public PaymentRes findByTxid(@PathVariable String txid) {
        return toResponse(paymentService.findByTxid(txid));
    }

    private PaymentRes toResponse(Payment payment) {
        return PaymentRes.from(payment, qrCodeService.generate(payment.getCopyPaste()));
    }
}
