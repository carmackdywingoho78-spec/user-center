package org.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.example.common.ClientException;
import org.example.common.UserContext;
import org.example.dto.LinkCreateReqDTO;
import org.example.dto.LinkCreateRespDTO;
import org.example.entity.GroupDO;
import org.example.entity.LinkDO;
import org.example.entity.LinkGotoDO;
import org.example.mapper.GroupMapper;
import org.example.mapper.LinkGotoMapper;
import org.example.mapper.LinkMapper;
import org.example.util.ShortUriUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkMapper linkMapper;
    private final LinkGotoMapper linkGotoMapper;
    private final GroupMapper groupMapper;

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
        // 1. 拼完整短链
        String fullShortUrl = domain + "/" + shortUri;;

        // 2. 查路由表拿 gid（按 full_short_url 分片 → 只查 1 张）
        LinkGotoDO linkGoto = linkGotoMapper.selectOne(new LambdaQueryWrapper<LinkGotoDO>()
                .eq(LinkGotoDO::getFullShortUrl, fullShortUrl));
        if (linkGoto == null) {
            response.sendError(404);   // 短链不存在
            return;
        }

        // 3. 带着 gid 查主表（按 gid 分片 → 只查 1 张）
        LinkDO link = linkMapper.selectOne(new LambdaQueryWrapper<LinkDO>()
                .eq(LinkDO::getGid,linkGoto.getGid())
                .eq(LinkDO::getFullShortUrl, fullShortUrl)
                .eq(LinkDO::getEnableStatus, 0));   // 0 = 启用
        if (link == null) {
            response.sendError(404);  // 被删了或被停用了，怎么处理？
            return;
        }

        // 4. 跳转
        response.sendRedirect(link.getOriginUrl());
    }
}
