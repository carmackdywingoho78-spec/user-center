package org.example.service;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.hutool.core.bean.BeanUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.example.common.ClientException;
import org.example.common.RedisKeyConstant;
import org.example.common.UserContext;
import org.example.dto.LinkCreateReqDTO;
import org.example.dto.LinkCreateRespDTO;
import org.example.dto.LinkPageReqDTO;
import org.example.dto.LinkPageRespDTO;
import org.example.dto.LinkUpdateReqDTO;
import org.example.entity.GroupDO;
import org.example.entity.LinkDO;
import org.example.entity.LinkGotoDO;
import org.example.mapper.GroupMapper;
import org.example.mapper.LinkGotoMapper;
import org.example.mapper.LinkMapper;
import org.example.mq.LinkAuditProducer;
import org.example.util.ShortUriUtil;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkMapper linkMapper;
    private final LinkGotoMapper linkGotoMapper;
    private final GroupMapper groupMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedissonClient redissonClient;
    private final LinkRiskService linkRiskService;
    private final LinkAuditProducer linkAuditProducer;

    @Value("${short-link.domain}")      // 读 yml 里的 nurl.ink
    private String domain;

    @Transactional(rollbackFor = Exception.class)
    public LinkCreateRespDTO createLink(LinkCreateReqDTO req) {
        // 1. 校验分组是不是当前用户的（不校验的话，知道别人的 gid 就能往别人分组里塞短链）
        String username = UserContext.get();
        boolean groupExists = groupMapper.exists(new LambdaQueryWrapper<GroupDO>()
                .eq(GroupDO::getUsername, username)
                .eq(GroupDO::getGid, req.getGid()));
        if (!groupExists) {
            throw new ClientException("分组不存在");
        }

        // 1.5 过期填空 D：有效期校验。选了"自定义"(validDateType == 1) 时：
        //   validDate 为空，或者早于现在 → throw new ClientException("有效期必须晚于当前时间")
        //   提示：Integer 比较用 Integer.valueOf(1).equals(req.getValidDateType())，避免空指针
        if (Integer.valueOf(1).equals(req.getValidDateType())) {
            if (req.getValidDate() == null || req.getValidDate().before(new Date())) {
                throw new ClientException("有效期必须晚于当前时间");
            }
        }


        // 1.6 风控填空 C：规则层校验长链接，一行代码（调用 linkRiskService 的方法）
        linkRiskService.checkOriginUrl(req.getOriginUrl());

        // 2. 生成短链码
        String shortUri = generateShortUri(req.getOriginUrl());
        String fullShortUrl = domain + "/" + shortUri;

        // 3. 组装 t_link 的一行
        LinkDO link = new LinkDO();
        link.setDomain(domain);
        link.setShortUri(shortUri);
        link.setFullShortUrl(fullShortUrl);
        link.setOriginUrl(req.getOriginUrl());
        link.setGid(req.getGid());
        link.setClickNum(0);
        link.setEnableStatus(0);
        link.setCreatedType(1);   // 1：控制台创建
        link.setValidDateType(req.getValidDateType() == null ? 0 : req.getValidDateType());
        link.setValidDate(req.getValidDate());
        link.setDescribe(req.getDescribe());
        link.setCreateTime(new Date());
        link.setUpdateTime(new Date());
        link.setDelTime(0L);
        link.setDelFlag(0);
        // 填空 ④：新建的短链审核状态设成"待审"（不依赖数据库默认值，代码里写清楚意图）
        link.setAuditStatus(0);

        // 4. 组装 t_link_goto 的一行（只存 短链 → gid）
        LinkGotoDO linkGoto = new LinkGotoDO();
        linkGoto.setGid(req.getGid());
        linkGoto.setFullShortUrl(fullShortUrl);

        // 5. 两张表一起插。唯一索引是最后的兜底：并发时两个请求都查到"不重复"，
        //    后插的那个会撞索引抛 DuplicateKeyException，事务回滚，两张表都不留数据
        try {
            linkMapper.insert(link);
            linkGotoMapper.insert(linkGoto);
        } catch (DuplicateKeyException e) {
            throw new ClientException("短链接生成重复，请重试");
        }

        // 5.5 风控填空 ③：发审核消息（一行，调用 linkAuditProducer 的 sendAfterCommit）
        //    想一想：为什么放在 insert 之后，而不是放在最前面？
        linkAuditProducer.sendAfterCommit(link);


        // 6. 返回给前端
        LinkCreateRespDTO resp = new LinkCreateRespDTO();
        resp.setGid(req.getGid());
        resp.setOriginUrl(req.getOriginUrl());
        resp.setFullShortUrl(fullShortUrl);
        return resp;
    }

    /** 生成一个没被用过的短链码，最多试 10 次 */
    private String generateShortUri(String originUrl) {
        for (int i = 0; i < 10; i++) {
            // 加盐：长链接 + 随机 UUID，同一个长链接每次结果也不同
            String shortUri = ShortUriUtil.generate(originUrl + UUID.randomUUID());
            String fullShortUrl = domain + "/" + shortUri;
            // 去路由表查（按短链分片，只查 1 张表）
            boolean exists = linkGotoMapper.exists(new LambdaQueryWrapper<LinkGotoDO>()
                    .eq(LinkGotoDO::getFullShortUrl, fullShortUrl));
            if (!exists) {
                return shortUri;
            }
        }
        throw new ClientException("短链接生成太频繁，请稍后再试");
    }

    public void restoreUrl(String shortUri, HttpServletResponse response) throws IOException {
        String fullShortUrl = domain + "/" + shortUri;
        String key = RedisKeyConstant.GOTO_SHORT_LINK_KEY + fullShortUrl;

        // 1. 先查缓存
        String cached = stringRedisTemplate.opsForValue().get(key);

        // 2. 没命中 → 抢锁，只放一个人去查库
        if (cached == null) {
            RLock lock = redissonClient.getLock(RedisKeyConstant.LOCK_GOTO_SHORT_LINK_KEY + fullShortUrl);
            lock.lock();
            try {
                cached = stringRedisTemplate.opsForValue().get(key);   // 填空：双重检查，拿到锁后再干什么？
                if (cached == null) {
                    LinkDO link = queryLinkFromDb(fullShortUrl);
                    if (link == null) {
                        cached = RedisKeyConstant.NULL_VALUE;
                        stringRedisTemplate.opsForValue().set(key, cached, 30, TimeUnit.SECONDS);
                    } else {
                        cached = link.getOriginUrl();
                        long ttl = calcCacheSeconds(link);
                        stringRedisTemplate.opsForValue().set(key, cached, ttl, TimeUnit.SECONDS);
                    }
                }
            } finally {
                lock.unlock();   // 放在 finally 里，查库报错也一定会释放锁
            }
        }

        // 3. 统一处理结果
        if (RedisKeyConstant.NULL_VALUE.equals(cached)) {
            response.sendError(404);
            return;
        }
        response.sendRedirect(cached);
    }


    /** 查库拿短链，查不到 / 已停用 / 已过期 都返回 null（跳转时统一当 404 处理） */
    private LinkDO queryLinkFromDb(String fullShortUrl) {
        LinkGotoDO linkGoto = linkGotoMapper.selectOne(new LambdaQueryWrapper<LinkGotoDO>()
                .eq(LinkGotoDO::getFullShortUrl, fullShortUrl));
        if (linkGoto == null) {
            return null;
        }
        LinkDO link = linkMapper.selectOne(new LambdaQueryWrapper<LinkDO>()
                .eq(LinkDO::getGid, linkGoto.getGid())
                .eq(LinkDO::getFullShortUrl, fullShortUrl)
                .eq(LinkDO::getEnableStatus, 0));
        if (link == null) {
            return null;
        }
        // 过期填空 A：过期校验。有效期类型是"自定义"(1)，并且 validDate 已经早于现在 → 当它不存在，返回 null
        //   提示：Date 有个方法 before(另一个Date)；"现在" 就是 new Date()
        if(Integer.valueOf(1).equals(link.getValidDateType())&&link.getValidDate()!=null&&link.getValidDate().before(new Date())){
            return null;
        }

        return link;
    }

    /**
     * 跳转缓存存多久（秒）。
     * 永久短链：1 天 + 随机 0~10 分钟（随机数防缓存雪崩，之前就有）。
     * 有有效期的短链：不能超过"离过期还剩多久"，否则缓存里的长链接还会继续跳转。
     */
    private long calcCacheSeconds(LinkDO link) {
        long defaultSeconds = 24 * 60 * 60 + RandomUtil.randomInt(0, 600);
        if (link.getValidDateType() == null || link.getValidDateType() == 0 || link.getValidDate() == null) {
            return defaultSeconds;
        }
        // 过期填空 B：算出离过期还剩多少秒 remainSeconds
        //   提示：(validDate 的毫秒时间戳 - 当前毫秒时间戳) / 1000，Date 取毫秒用 getTime()
        long remainSeconds = (link.getValidDate().getTime()-System.currentTimeMillis())/1000;

        // 过期填空 C：返回 defaultSeconds 和 remainSeconds 里【较小】的那个
        //   提示：Math.???(a, b)。另外 Redis 的过期时间必须 > 0，remainSeconds 小于 1 时至少给 1
        return Math.max(Math.min(defaultSeconds,remainSeconds), 1);
    }

    // ======================= 修改短链 =======================
    // 注意：这里故意【不加】@Transactional。
    // 只有一条 update 语句，它执行完就自动提交了，接着删缓存，顺序就是"先更新库，再删缓存"。
    // 如果加了事务，删缓存会发生在【提交之前】，别人可能在提交前把旧值又读回 Redis。
    public void updateLink(LinkUpdateReqDTO req) {
        // 1. 校验分组是不是当前用户的（防止改别人的短链）
        checkGroupBelongsToUser(req.getGid());

        // 1.5 风控填空 D：修改也能换长链接，同样要过规则层。想一想：不加的话坏人会怎么绕过？
        linkRiskService.checkOriginUrl(req.getOriginUrl());

        // 1.6 查出修改前的短链，用来判断"长链接有没有变"
        LinkDO oldLink = linkMapper.selectOne(new LambdaQueryWrapper<LinkDO>()
                .eq(LinkDO::getGid, req.getGid())
                .eq(LinkDO::getFullShortUrl, req.getFullShortUrl()));
        if (oldLink == null) {
            throw new ClientException("短链接不存在");
        }
        // 重审填空 ①：长链接变了没有？用 Objects.equals 比较新旧 originUrl（它能处理 null，不会空指针）
        boolean urlChanged = !Objects.equals(oldLink.getOriginUrl(), req.getOriginUrl());

        // 重审填空 ②：防"启用被拒短链"绕过。
        //   长链接没变 + 这条短链审核被拒（auditStatus == 2）+ 这次请求想启用它（enableStatus == 0）
        //   → throw new ClientException("审核未通过的短链不能启用")
        //   想一想：不加这条，坏人怎么让一条被停用的钓鱼短链重新生效？
        if(!urlChanged&&Integer.valueOf(2).equals(oldLink.getAuditStatus())&&Integer.valueOf(0).equals(req.getEnableStatus())){
            throw new ClientException("审核未通过的短链不能启用");
        }


        // 2. 更新 t_link。where 条件必须带 gid：gid 是分片键，
        //    带上它 ShardingSphere 只改 1 张分表；不带就会 16 张表全扫一遍
        LambdaUpdateWrapper<LinkDO> wrapper = new LambdaUpdateWrapper<LinkDO>()
                .eq(LinkDO::getGid, req.getGid())
                .eq(LinkDO::getFullShortUrl, req.getFullShortUrl())
                .set(LinkDO::getOriginUrl, req.getOriginUrl())
                .set(LinkDO::getDescribe, req.getDescribe())
                .set(LinkDO::getValidDateType, req.getValidDateType() == null ? 0 : req.getValidDateType())
                .set(LinkDO::getValidDate, req.getValidDate())
                .set(LinkDO::getUpdateTime, new Date());
        if (req.getEnableStatus() != null) {
            wrapper.set(LinkDO::getEnableStatus, req.getEnableStatus());
        }
        // 重审填空 ③：长链接变了 → 审核状态打回待审(0)，风险分和原因清空(set 成 null)
        //   提示：if (urlChanged) { wrapper.set(...).set(...).set(...); }
        if(urlChanged){
            wrapper.set(LinkDO::getAuditStatus,0)
                    .set(LinkDO::getRiskScore,null)
                    .set(LinkDO::getRiskReason,null);
        }

        // 填空 ①：执行更新，拿到"影响了几行"
        int rows = linkMapper.update(null,wrapper); // ← 改成调用 linkMapper 的 update 方法（实体传 null，条件传 wrapper）

        // 填空 ②：一行都没改到，说明这个分组下没有这条短链（或已被删除），该怎么处理？
        //        提示：参考 createLink 里分组不存在时怎么做的
        if(rows==0){
            throw new ClientException("短链接不存在");
        }

        // 3. 填空 ③：库改完了，删掉跳转缓存（key 怎么拼？参考 restoreUrl）
        //        为什么是"删"而不是"把新值 set 进去"？写在讲解里了
        String key = RedisKeyConstant.GOTO_SHORT_LINK_KEY + req.getFullShortUrl();
        stringRedisTemplate.delete(key);

        // 4. 重审填空 ④：长链接变了 → 发一条审核消息，让大模型按【新】长链接重新打分
        //   提示：消息要用新的 originUrl。先 oldLink.setOriginUrl(req.getOriginUrl())，再 linkAuditProducer.sendAfterCommit(oldLink)
        //   这个方法没有 @Transactional，sendAfterCommit 会走"没有事务直接发"的分支；update 已经自动提交，所以没问题
        if (urlChanged) {
            oldLink.setOriginUrl(req.getOriginUrl());
            linkAuditProducer.sendAfterCommit(oldLink);
        }

    }

    // ======================= 删除短链 =======================
    // 逻辑删除：不真删行，把 del_flag 改成 1，同时把 del_time 改成当前时间戳。
    // 为什么还要改 del_time？唯一索引是 (full_short_url, del_time)：
    //   未删除的都是 del_time=0；删掉的变成时间戳，就不会和以后同名的新短链冲突。
    // MyBatis-Plus 自带的 deleteById 只会改 del_flag，不会改 del_time，所以这里自己写 update。
    public void deleteLink(String gid, String fullShortUrl) {
        // 1. 填空 ④：校验分组归属（一行代码，用下面的 checkGroupBelongsToUser）
        checkGroupBelongsToUser(gid);
        // 2. 逻辑删除。@TableLogic 会自动在 where 里加 del_flag = 0，所以删过的不会被删第二次
        LambdaUpdateWrapper<LinkDO> wrapper = new LambdaUpdateWrapper<LinkDO>()
                .eq(LinkDO::getGid, gid)
                .eq(LinkDO::getFullShortUrl, fullShortUrl)
                .set(LinkDO::getDelFlag, 1)
                // 填空 ⑤：把 del_time 设成当前毫秒时间戳（System.???）
                .set(LinkDO::getDelTime,System.currentTimeMillis())
                .set(LinkDO::getUpdateTime, new Date());
        int rows = linkMapper.update(null, wrapper);
        if (rows == 0) {
            throw new ClientException("短链接不存在");
        }

        // 3. 填空 ⑥：删缓存（和修改里的填空 ③ 一样）
        String key = RedisKeyConstant.GOTO_SHORT_LINK_KEY + fullShortUrl;
        stringRedisTemplate.delete(key);
        // 说明：t_link_goto 路由表那一行这里先不删。
        //   留着它，generateShortUri 查重时这个短链码就不会被别人再用，避免"旧短链被别人复用"。
        //   跳转时 queryLinkFromDb 查 t_link 会因为 del_flag=1 查不到 → 返回 404，没问题。
    }

    // ======================= 分页查询 =======================
    public IPage<LinkPageRespDTO> pageLink(LinkPageReqDTO req) {
        // 1. 校验分组归属：不校验的话，猜到别人的 gid 就能看别人的短链
        checkGroupBelongsToUser(req.getGid());

        // 2. 查询条件。gid 是分片键：带上它，ShardingSphere 只路由到 1 张分表；
        //    @TableLogic 会自动补 del_flag = 0，所以删掉的短链不用自己过滤
        LambdaQueryWrapper<LinkDO> wrapper = new LambdaQueryWrapper<LinkDO>()
                // 填空 ②：按 gid 过滤（参考 updateLink 里的 .eq 写法）
                .eq(LinkDO::getGid, req.getGid())
                .eq(LinkDO::getEnableStatus, 0)          // 只看启用的
                .orderByDesc(LinkDO::getCreateTime);     // 新建的排前面

        // 3. 填空 ③：执行分页查询
        //    提示：new Page<>(第几页, 每页几条) 交给 linkMapper.selectPage(page, wrapper)
        IPage<LinkDO> resultPage = new Page<LinkDO>(req.getCurrent(),req.getSize());
        linkMapper.selectPage(resultPage,wrapper);

        // 4. 填空 ④：把 IPage<LinkDO> 转成 IPage<LinkPageRespDTO>
        //    提示：resultPage.convert(each -> BeanUtil.toBean(each, ???.class))
        //    convert 只换 records 里的每一行，total / current / size 原样保留
        return resultPage.convert(each -> BeanUtil.toBean(each, LinkPageRespDTO.class));
    }

    /** 校验分组属于当前登录用户，不属于就抛异常 */
    private void checkGroupBelongsToUser(String gid) {
        boolean groupExists = groupMapper.exists(new LambdaQueryWrapper<GroupDO>()
                .eq(GroupDO::getUsername, UserContext.get())
                .eq(GroupDO::getGid, gid));
        if (!groupExists) {
            throw new ClientException("分组不存在");
        }
    }

}
