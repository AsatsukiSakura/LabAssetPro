package app.config;

import app.entity.User;
import app.mapper.UserMapper;
import cn.dev33.satoken.stp.StpInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class StpInterfaceImpl implements StpInterface {

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return null;
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        User user = userMapper.selectById(Long.parseLong(loginId.toString()));
        if (user == null || user.getRole() == null) {
            return Collections.emptyList();
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            return Collections.singletonList("UNACTIVATED");
        }
        return Collections.singletonList(user.getRole().getCode());
    }
}
