package org.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.example.common.UserContext;
import org.example.dto.GroupRespDTO;
import org.example.dto.GroupSortReqDTO;
import org.example.dto.GroupUpdateReqDTO;
import org.example.entity.GroupDO;
import org.example.mapper.GroupMapper;
import org.example.util.RandomGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupMapper groupMapper;

    public void saveGroup(String name) {
        // 第1步：当前登录用户，从口袋里取（拦截器已经放进去了）
        String username = UserContext.get();

        // 第2、3步：生成 gid，重复就重新生成
        String gid;
        do {
            gid = RandomGenerator.generate(6);
        } while (hasGid(username, gid));

        // 第4步：组装对象，插入数据库
        GroupDO group = new GroupDO();
        group.setGid(gid);
        group.setName(name);
        group.setUsername(username);
        group.setSortOrder(0);
        group.setCreateTime(new Date());
        group.setUpdateTime(new Date());
        group.setDelFlag(0);
        groupMapper.insert(group);
    }

    // 查这个用户下有没有这个 gid，有就返回 true
    private boolean hasGid(String username, String gid) {
        LambdaQueryWrapper<GroupDO> wrapper = new LambdaQueryWrapper<GroupDO>()
                .eq(GroupDO::getUsername, username)   // WHERE username = ?
                .eq(GroupDO::getGid, gid);            //   AND gid = ?
        return groupMapper.selectOne(wrapper) != null;
    }

    public List<GroupRespDTO> listGroup(){
        String username = UserContext.get();
        LambdaQueryWrapper<GroupDO> wrapper = new LambdaQueryWrapper<GroupDO>()
                .eq(GroupDO::getUsername,username)
                .orderByAsc(GroupDO::getSortOrder)
                .orderByDesc(GroupDO::getUpdateTime);
        List<GroupDO> groupDOList= groupMapper.selectList(wrapper);

        List<GroupRespDTO> result = new ArrayList<>();
        for (GroupDO group : groupDOList) {
            GroupRespDTO dto = new GroupRespDTO();
            dto.setGid(group.getGid());
            dto.setName(group.getName());
            dto.setSortOrder(group.getSortOrder());
            result.add(dto);
        }
        return result;
    }

    /**
     * 修改
     * @param req
     */
    public void updateGroup(GroupUpdateReqDTO req){
        String username = UserContext.get();
        LambdaQueryWrapper<GroupDO> wrapper= new LambdaQueryWrapper<GroupDO>()
                .eq(GroupDO::getUsername,username)
                .eq(GroupDO::getGid,req.getGid());
        GroupDO group = new GroupDO();
        group.setName(req.getName());
        group.setUpdateTime(new Date());
        groupMapper.update(group,wrapper);
    }

    /**
     * 删除
     * @param gid
     */
    public void deleteGroup(String gid) {
        String username = UserContext.get();
        LambdaQueryWrapper<GroupDO> wrapper = new LambdaQueryWrapper<GroupDO>()
                .eq(GroupDO::getUsername,username)
                .eq(GroupDO::getGid,gid);   // 和上面第 2 步一模一样，只是 gid 换成参数
        groupMapper.delete(wrapper);                     // 调哪个方法？
    }

    @Transactional
    public void sortGroup(List<GroupSortReqDTO> list) {
        String username = UserContext.get();
        for (GroupSortReqDTO item : list) {
            LambdaQueryWrapper<GroupDO> wrapper = new LambdaQueryWrapper<GroupDO>()
                    .eq(GroupDO::getUsername,username)
                    .eq(GroupDO::getGid,item.getGid());
            // 1. wrapper：username + item 的 gid
            // 2. new GroupDO，set sortOrder 和 updateTime
            GroupDO group = new GroupDO();
            group.setSortOrder(item.getSortOrder());
            group.setUpdateTime(new Date());
            // 3. groupMapper.update(...)
            groupMapper.update(group,wrapper);
        }
    }
}
