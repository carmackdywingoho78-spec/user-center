package org.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.example.common.ClientException;
import org.example.dto.UserRegisterReqDTO;
import org.example.entity.UserDO;
import org.example.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public void register(UserRegisterReqDTO req) {
        // 1. 查重：给用户友好提示
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<UserDO>().eq(UserDO::getUsername, req.getUsername()));
        if (count > 0) {
            throw new ClientException("用户名已存在");
        }
        // 2. 组装实体，密码加密
        UserDO user = new UserDO();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setPhone(req.getPhone());
        // 3. 插入：并发下唯一索引兜底
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new ClientException("用户名已存在");
        }
    }
}