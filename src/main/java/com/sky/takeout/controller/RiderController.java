package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Delivery;
import com.sky.takeout.entity.Rider;
import com.sky.takeout.mapper.DeliveryMapper;
import com.sky.takeout.mapper.RiderMapper;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD over RIDER. rider_status is 0 disabled, 1 available, 2 busy; the
 * delivery triggers own the 1/2 transitions, so this endpoint refuses to set
 * a rider busy by hand.
 */
@RestController
@RequestMapping("/api/admin/rider")
public class RiderController {

    private final RiderMapper riders;
    private final DeliveryMapper deliveries;

    public RiderController(RiderMapper riders, DeliveryMapper deliveries) {
        this.riders = riders;
        this.deliveries = deliveries;
    }

    public record RiderForm(String riderName, String riderPhone) {}

    @GetMapping
    public ApiResponse<List<Rider>> list() {
        return ApiResponse.ok(riders.selectList(
                new LambdaQueryWrapper<Rider>().orderByAsc(Rider::getRiderId)));
    }

    @PostMapping
    public ApiResponse<Rider> create(@RequestBody RiderForm form) {
        validate(form, null);
        Rider rider = new Rider();
        rider.setRiderName(form.riderName().trim());
        rider.setRiderPhone(form.riderPhone().trim());
        rider.setRiderStatus(1);
        riders.insert(rider);
        return ApiResponse.ok(rider);
    }

    @PutMapping("/{id}")
    public ApiResponse<Rider> update(@PathVariable Integer id, @RequestBody RiderForm form) {
        Rider rider = riders.selectById(id);
        if (rider == null) {
            throw new ApiException("That rider no longer exists");
        }
        validate(form, id);
        rider.setRiderName(form.riderName().trim());
        rider.setRiderPhone(form.riderPhone().trim());
        riders.updateById(rider);
        return ApiResponse.ok(rider);
    }

    @PutMapping("/{id}/status/{status}")
    public ApiResponse<Void> setStatus(@PathVariable Integer id, @PathVariable Integer status) {
        if (status != 0 && status != 1) {
            throw new ApiException("Only 0 (disabled) and 1 (available) can be set by hand; "
                    + "the delivery triggers set a rider busy.");
        }
        Rider rider = riders.selectById(id);
        if (rider == null) {
            throw new ApiException("That rider no longer exists");
        }
        if (rider.getRiderStatus() == 2) {
            throw new ApiException("This rider is out on a delivery right now");
        }
        rider.setRiderStatus(status);
        riders.updateById(rider);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        if (riders.selectById(id) == null) {
            throw new ApiException("That rider no longer exists");
        }
        long history = deliveries.selectCount(
                new LambdaQueryWrapper<Delivery>().eq(Delivery::getRiderId, id));
        if (history > 0) {
            throw new ApiException("This rider has " + history
                    + " delivery record(s). Disable the rider instead.");
        }
        riders.deleteById(id);
        return ApiResponse.ok();
    }

    private void validate(RiderForm form, Integer excludeId) {
        if (form == null || form.riderName() == null || form.riderName().isBlank()) {
            throw new ApiException("The rider name is required");
        }
        if (form.riderPhone() == null || form.riderPhone().isBlank()) {
            throw new ApiException("The rider phone number is required");
        }
        LambdaQueryWrapper<Rider> query = new LambdaQueryWrapper<Rider>()
                .eq(Rider::getRiderPhone, form.riderPhone().trim());
        if (excludeId != null) {
            query.ne(Rider::getRiderId, excludeId);
        }
        if (riders.selectCount(query) > 0) {
            throw new ApiException("That phone number already belongs to another rider");
        }
    }
}
