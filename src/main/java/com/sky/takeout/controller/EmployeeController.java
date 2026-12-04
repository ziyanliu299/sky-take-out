package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Delivery;
import com.sky.takeout.entity.Employee;
import com.sky.takeout.mapper.DeliveryMapper;
import com.sky.takeout.mapper.EmployeeMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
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

/** CRUD over EMPLOYEE. Hashes never leave the server. */
@RestController
@RequestMapping("/api/admin/employee")
public class EmployeeController {

    private final EmployeeMapper employees;
    private final DeliveryMapper deliveries;
    private final PasswordEncoder encoder;

    public EmployeeController(EmployeeMapper employees, DeliveryMapper deliveries, PasswordEncoder encoder) {
        this.employees = employees;
        this.deliveries = deliveries;
        this.encoder = encoder;
    }

    public record EmployeeForm(String username, String password, String name, Integer status) {}

    public record EmployeeView(Integer employeeId, String username, String name, Integer status) {}

    @GetMapping
    public ApiResponse<List<EmployeeView>> list() {
        return ApiResponse.ok(employees.selectList(
                        new LambdaQueryWrapper<Employee>().orderByAsc(Employee::getEmployeeId))
                .stream()
                .map(e -> new EmployeeView(e.getEmployeeId(), e.getUsername(), e.getName(), e.getStatus()))
                .toList());
    }

    @PostMapping
    public ApiResponse<EmployeeView> create(@RequestBody EmployeeForm form) {
        if (form == null || form.username() == null || form.username().isBlank()) {
            throw new ApiException("The username is required");
        }
        if (form.password() == null || form.password().length() < 6) {
            throw new ApiException("The password must be at least 6 characters");
        }
        if (form.name() == null || form.name().isBlank()) {
            throw new ApiException("The employee name is required");
        }
        if (employees.selectCount(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getUsername, form.username().trim())) > 0) {
            throw new ApiException("That username is already taken");
        }
        Employee employee = new Employee();
        employee.setUsername(form.username().trim());
        employee.setPasswordHash(encoder.encode(form.password()));
        employee.setName(form.name().trim());
        employee.setStatus(form.status() == null ? 1 : form.status());
        employees.insert(employee);
        return ApiResponse.ok(new EmployeeView(employee.getEmployeeId(), employee.getUsername(),
                employee.getName(), employee.getStatus()));
    }

    /** The password is only rewritten when the form carries a new one. */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Integer id, @RequestBody EmployeeForm form) {
        Employee employee = employees.selectById(id);
        if (employee == null) {
            throw new ApiException("That employee no longer exists");
        }
        if (form.name() != null && !form.name().isBlank()) {
            employee.setName(form.name().trim());
        }
        if (form.password() != null && !form.password().isBlank()) {
            if (form.password().length() < 6) {
                throw new ApiException("The password must be at least 6 characters");
            }
            employee.setPasswordHash(encoder.encode(form.password()));
        }
        employees.updateById(employee);
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/status/{status}")
    public ApiResponse<Void> setStatus(@RequestAttribute("employeeId") Integer me,
                                       @PathVariable Integer id, @PathVariable Integer status) {
        if (status != 0 && status != 1) {
            throw new ApiException("The status must be 0 (disabled) or 1 (active)");
        }
        if (me.equals(id)) {
            throw new ApiException("You cannot disable your own account");
        }
        Employee employee = employees.selectById(id);
        if (employee == null) {
            throw new ApiException("That employee no longer exists");
        }
        employee.setStatus(status);
        employees.updateById(employee);
        return ApiResponse.ok();
    }

    /** DELIVERY references EMPLOYEE, so anyone who has assigned a rider stays. */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@RequestAttribute("employeeId") Integer me, @PathVariable Integer id) {
        if (me.equals(id)) {
            throw new ApiException("You cannot delete your own account");
        }
        if (employees.selectById(id) == null) {
            throw new ApiException("That employee no longer exists");
        }
        long assignments = deliveries.selectCount(
                new LambdaQueryWrapper<Delivery>().eq(Delivery::getEmployeeId, id));
        if (assignments > 0) {
            throw new ApiException("This employee has " + assignments
                    + " delivery assignment(s) on record. Disable the account instead.");
        }
        employees.deleteById(id);
        return ApiResponse.ok();
    }
}
