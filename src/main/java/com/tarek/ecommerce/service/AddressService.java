package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.AddressRequest;
import com.tarek.ecommerce.dto.response.AddressResponse;
import com.tarek.ecommerce.entity.Address;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final UserRepository userRepository;

    public AddressService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public List<AddressResponse> add(Long userId, AddressRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        boolean duplicate = user.getAddresses().stream().anyMatch(address ->
                address.getCity().equals(request.city())
                        && address.getPhone().equals(request.phone())
                        && address.getAlias().equals(request.alias())
                        && address.getDetails().equals(request.details()));
        if (!duplicate) {
            Address address = new Address();
            address.setUser(user);
            address.setCity(request.city());
            address.setPhone(request.phone());
            address.setAlias(request.alias());
            address.setDetails(request.details());
            user.getAddresses().add(address);
            userRepository.save(user);
        }
        return user.getAddresses().stream().map(AddressResponse::from).toList();
    }

    @Transactional
    public void remove(Long userId, Long addressId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        user.getAddresses().removeIf(address -> address.getId().equals(addressId));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return user.getAddresses().stream().map(AddressResponse::from).toList();
    }
}
