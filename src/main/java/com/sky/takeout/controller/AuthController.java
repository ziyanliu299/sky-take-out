package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Customer;
import com.sky.takeout.entity.Employee;
import com.sky.takeout.mapper.CustomerMapper;
import com.sky.takeout.mapper.EmployeeMapper;
import com.sky.takeout.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login for the two roles in the design: EMPLOYEE for the management side and
 * CUSTOMER for the ordering side. Passwords are stored as BCrypt hashes in
 * password_hash and are never returned to the client.
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final EmployeeMapper employees;
    private final CustomerMapper customers;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(EmployeeMapper employees, CustomerMapper customers,
                          PasswordEncoder encoder, JwtService jwt) {
        this.employees = employees;
        this.customers = customers;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public record Credentials(String username, String password) {}

    public record Session(String token, Integer id, String username, String name, String role) {}

    @PostMapping("/admin/employee/login")
    public ApiResponse<Session> employeeLogin(@RequestBody Credentials body) {
        require(body);
        Employee employee = employees.selectOne(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getUsername, body.username().trim()));
        if (employee == null || !encoder.matches(body.password(), employee.getPasswordHash())) {
            throw new ApiException("Incorrect username or password");
        }
        if (employee.getStatus() == 0) {
            throw new ApiException("This account has been disabled. Contact a manager.");
        }
        String token = jwt.createEmployeeToken(employee.getEmployeeId(), employee.getUsername());
        return ApiResponse.ok(new Session(token, employee.getEmployeeId(),
                employee.getUsername(), employee.getName(), "ADMIN"));
    }

    @PostMapping("/user/login")
    public ApiResponse<Session> customerLogin(@RequestBody Credentials body) {
        require(body);
        Customer customer = customers.selectOne(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getUsername, body.username().trim()));
        if (customer == null || !encoder.matches(body.password(), customer.getPasswordHash())) {
            throw new ApiException("Incorrect username or password");
        }
        String token = jwt.createCustomerToken(customer.getCustomerId(), customer.getUsername());
        return ApiResponse.ok(new Session(token, customer.getCustomerId(),
                customer.getUsername(), customer.getUsername(), "USER"));
    }

    @PostMapping("/user/register")
    public ApiResponse<Session> register(@RequestBody Credentials body) {
        require(body);
        String username = body.username().trim();
        if (username.length() < 3 || username.length() > 32) {
            throw new ApiException("The username must be between 3 and 32 characters");
        }
        if (body.password().length() < 6) {
            throw new ApiException("The password must be at least 6 characters");
        }
        if (customers.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getUsername, username)) > 0) {
            throw new ApiException("That username is already taken");
        }
        Customer customer = new Customer();
        customer.setUsername(username);
        customer.setPasswordHash(encoder.encode(body.password()));
        customers.insert(customer);

        String token = jwt.createCustomerToken(customer.getCustomerId(), username);
        return ApiResponse.ok(new Session(token, customer.getCustomerId(), username, username, "USER"));
    }

    private void require(Credentials body) {
        if (body == null || body.username() == null || body.username().isBlank()
                || body.password() == null || body.password().isBlank()) {
            throw new ApiException("Both a username and a password are required");
        }
    }
}
