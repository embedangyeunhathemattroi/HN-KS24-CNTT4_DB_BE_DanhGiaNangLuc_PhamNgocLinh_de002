package vn.rikkei.cinemabox.customer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import vn.rikkei.cinemabox.common.*;

@Service
public class CustomerService {
    private final CustomerRepository repo;

    public CustomerService(CustomerRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest req) {
        if (repo.existsByEmail(req.email()))
            throw new BusinessException(HttpStatus.CONFLICT,
                    "CONFLICT", "Email đã tồn tại");
        Customer c = new Customer();
        c.setFullName(req.fullName());
        c.setEmail(req.email());
        c.setPhone(req.phone());
        c.setMemberLevel(req.memberLevel() == null ? "STANDARD" : req.memberLevel());
        return CustomerResponse.from(repo.saveAndFlush(c));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        return CustomerResponse
                .from(repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách " + id)));
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> list(int page, int size) {
        if (page < 0 || size < 1 || size > 20)
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "BAD_REQUEST", "page hoặc size không hợp lệ");
        if ((long) page * size > Integer.MAX_VALUE) {
            return PageResponse.from(new PageImpl<CustomerResponse>(java.util.List.of(),
                    PageRequest.of(page, size), repo.count()));
        }
        return PageResponse.from(repo.findAll(PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")))).map(CustomerResponse::from));
    }
}
