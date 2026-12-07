package org.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.example.common.ClientException;
import org.example.common.RedisKeyConstant;
import org.example.dto.UserRegisterReqDTO;
import org.example.entity.UserDO;
import org.example.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.example.dto.UserLoginReqDTO;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final StringRedisTemplate stringRedisTemplate;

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

    public String login(UserLoginReqDTO req) {
        // 1. 根据用户名查用户
        //    参考 register 里的 LambdaQueryWrapper，这次用 userMapper.selectOne(...)，返回 UserDO
        UserDO user = userMapper.selectOne(new LambdaQueryWrapper<UserDO>().eq(UserDO::getUsername,req.getUsername()));

        // 2. 用户为 null → throw new ClientException("用户名或密码错误");
        if(user == null){
            throw new ClientException("用户名或密码错误");
        }
        // 3. 核对密码：passwordEncoder.matches(用户输入的明文, user.getPassword())
        //    结果为 false → 抛同样的异常
        if(!passwordEncoder.matches(req.getPassword(),user.getPassword())){
            throw new ClientException("用户名或密码错误");
        }

        // 4. 生成 token（你刚学的 UUID）
        String token = UUID.randomUUID().toString();

        // 5. 存进 Redis，30 分钟过期：
        //    stringRedisTemplate.opsForValue().set("login:token:" + token, user.getUsername(), 30, TimeUnit.MINUTES);
        stringRedisTemplate.opsForValue().set("login:token:"+token,user.getUsername(),30, TimeUnit.MINUTES);
        // 6. 返回 token
        return token;
    }

    public void logout(String token) {
        stringRedisTemplate.delete(RedisKeyConstant.LOGIN_TOKEN_PREFIX + token);
    }
}