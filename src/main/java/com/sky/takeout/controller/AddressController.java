package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Address;
import com.sky.takeout.mapper.AddressMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** A customer's ADDRESS rows. Every lookup is scoped to the signed-in
 *  customer_id taken from the token, never from the request body. */
@RestController
@RequestMapping("/api/user/address")
public class AddressController {

    private final AddressMapper addresses;

    public AddressController(AddressMapper addresses) {
        this.addresses = addresses;
    }

    public record AddressForm(String recipientName, String recipientPhone,
                              String addressDetail, Integer isDefault) {}

    @GetMapping
    public ApiResponse<List<Address>> list(@RequestAttribute("customerId") Integer customerId) {
        return ApiResponse.ok(addresses.selectList(new LambdaQueryWrapper<Address>()
                .eq(Address::getCustomerId, customerId)
                .orderByDesc(Address::getIsDefault)
                .orderByAsc(Address::getAddressId)));
    }

    @PostMapping
    @Transactional
    public ApiResponse<Address> create(@RequestAttribute("customerId") Integer customerId,
                                       @RequestBody AddressForm form) {
        validate(form);
        Address address = new Address();
        address.setCustomerId(customerId);
        apply(address, form);

        boolean first = addresses.selectCount(new LambdaQueryWrapper<Address>()
                .eq(Address::getCustomerId, customerId)) == 0;
        address.setIsDefault(first || Integer.valueOf(1).equals(form.isDefault()) ? 1 : 0);

        if (address.getIsDefault() == 1) {
            clearDefault(customerId);
        }
        addresses.insert(address);
        return ApiResponse.ok(address);
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResponse<Address> update(@RequestAttribute("customerId") Integer customerId,
                                       @PathVariable Integer id, @RequestBody AddressForm form) {
        validate(form);
        Address address = owned(customerId, id);
        apply(address, form);
        if (Integer.valueOf(1).equals(form.isDefault())) {
            clearDefault(customerId);
            address.setIsDefault(1);
        }
        addresses.updateById(address);
        return ApiResponse.ok(address);
    }

    @PutMapping("/{id}/default")
    @Transactional
    public ApiResponse<Void> makeDefault(@RequestAttribute("customerId") Integer customerId,
                                         @PathVariable Integer id) {
        Address address = owned(customerId, id);
        clearDefault(customerId);
        address.setIsDefault(1);
        addresses.updateById(address);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@RequestAttribute("customerId") Integer customerId,
                                    @PathVariable Integer id) {
        owned(customerId, id);
        addresses.deleteById(id);
        return ApiResponse.ok();
    }

    private Address owned(Integer customerId, Integer addressId) {
        Address address = addresses.selectById(addressId);
        if (address == null || !address.getCustomerId().equals(customerId)) {
            throw new ApiException("That address is not in your address book");
        }
        return address;
    }

    private void clearDefault(Integer customerId) {
        addresses.update(null, new LambdaUpdateWrapper<Address>()
                .eq(Address::getCustomerId, customerId)
                .set(Address::getIsDefault, 0));
    }

    private void validate(AddressForm form) {
        if (form == null || form.recipientName() == null || form.recipientName().isBlank()) {
            throw new ApiException("The recipient name is required");
        }
        if (form.recipientPhone() == null || form.recipientPhone().isBlank()) {
            throw new ApiException("The recipient phone number is required");
        }
        if (form.addressDetail() == null || form.addressDetail().isBlank()) {
            throw new ApiException("The delivery address is required");
        }
    }

    private void apply(Address address, AddressForm form) {
        address.setRecipientName(form.recipientName().trim());
        address.setRecipientPhone(form.recipientPhone().trim());
        address.setAddressDetail(form.addressDetail().trim());
    }
}
