package com.api.SimplePayFlow.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    @Column(name = "customer_name", length = 100)
    private String name;

    @Column(name = "customer_email", length = 150)
    private String email;

    @Column(name = "customer_cpf", length = 11)
    private String cpf;
}
