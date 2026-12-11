package com.api.SimplePayFlow.Records;

import com.api.SimplePayFlow.Entity.Customer;

public record CustomerRes(
    String name,
    String email,
    String cpf
) {
    public static CustomerRes from(Customer customer) {
        if (customer == null)
            return null;
        return new CustomerRes(customer.getName(), customer.getEmail(), customer.getCpf());
    }
}
