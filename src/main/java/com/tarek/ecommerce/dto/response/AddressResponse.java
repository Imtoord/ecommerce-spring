package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.Address;

public record AddressResponse(Long id, String city, String phone, String alias, String details) {

    public static AddressResponse from(Address address) {
        return new AddressResponse(address.getId(), address.getCity(), address.getPhone(),
                address.getAlias(), address.getDetails());
    }
}
