package com.api.SimplePayFlow.Controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.api.SimplePayFlow.Records.PayReq;
import com.api.SimplePayFlow.Records.PaymentRes;
import com.api.SimplePayFlow.Service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("${app.endpoint-default}/simulator")
@RequiredArgsConstructor
public class SimulatorController {

    private final PaymentService paymentService;

    @PostMapping("/pay")
    public PaymentRes pay(@Valid @RequestBody PayReq req) {
        return PaymentRes.from(paymentService.pay(req.copyPaste()), null);
    }
}
