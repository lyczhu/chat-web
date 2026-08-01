package com.lawyus.chatweb.repository;

import com.lawyus.chatweb.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 用户仓库接口
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    /**
     * 根据用户名查找用户
     */
    Optional<User> findByUsername(String username);
    
    /**
     * 根据手机号查找用户
     */
    Optional<User> findByPhone(String phone);
    
    /**
     * 根据邮箱查找用户
     */
    Optional<User> findByEmail(String email);
    
    /**
     * 根据用户名、手机号或邮箱查找用户
     */
    @Query("SELECT u FROM User u WHERE u.username = :identifier OR u.phone = :identifier OR u.email = :identifier")
    Optional<User> findByIdentifier(@Param("identifier") String identifier);
    
    /**
     * 根据用户名、手机号或邮箱查找用户（三个参数）
     */
    @Query("SELECT u FROM User u WHERE u.username = :username OR u.phone = :phone OR u.email = :email")
    Optional<User> findByUsernameOrPhoneOrEmail(
            @Param("username") String username,
            @Param("phone") String phone,
            @Param("email") String email);
    
    /**
     * 检查用户名是否存在
     */
    boolean existsByUsername(String username);
    
    /**
     * 检查手机号是否存在
     */
    boolean existsByPhone(String phone);
    
    /**
     * 检查邮箱是否存在
     */
    boolean existsByEmail(String email);
    
    /**
     * 根据用户名和状态查找用户
     */
    Optional<User> findByUsernameAndStatus(String username, Integer status);

    @Query("SELECT u FROM User u WHERE u.status = 1 AND (" +
           "u.username LIKE %:keyword% OR u.phone LIKE %:keyword% OR u.email LIKE %:keyword%)")
    List<User> searchByKeyword(@Param("keyword") String keyword);
}