package com.careerradar.profile;

import com.careerradar.common.ApiException;
import com.careerradar.common.ApiResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Valid;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * CRUD for one profile list type, always scoped to the token's user.
 * Another user's id behaves exactly like a missing id (404).
 */
public abstract class ItemController<E extends OwnedItem<R>, R> {

    @PersistenceContext
    private EntityManager em;

    private final Class<E> type;
    private final Supplier<E> factory;

    protected ItemController(Class<E> type, Supplier<E> factory) {
        this.type = type;
        this.factory = factory;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<List<E>> list(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(em.createQuery(
                        "select e from " + type.getSimpleName() + " e where e.userId = :u order by e.id", type)
                .setParameter("u", userId(jwt))
                .getResultList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApiResponse<E> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody R req) {
        E item = factory.get();
        item.setUserId(userId(jwt));
        item.apply(req);
        em.persist(item);
        em.flush(); // surface unique violations here, mapped to 409
        return ApiResponse.ok(item);
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResponse<E> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody R req) {
        E item = find(userId(jwt), id);
        item.apply(req);
        em.flush();
        return ApiResponse.ok(item);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ApiResponse<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        em.remove(find(userId(jwt), id));
        return ApiResponse.ok(null);
    }

    private E find(Long userId, Long id) {
        E item = em.find(type, id);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "항목을 찾을 수 없습니다.");
        }
        return item;
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
