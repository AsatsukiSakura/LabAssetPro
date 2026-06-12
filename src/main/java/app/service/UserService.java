package app.service;

import app.common.Result;
import app.entity.OpLog;
import app.entity.User;
import app.mapper.OpLogMapper;
import app.mapper.UserMapper;
import app.model.dto.user.*;
import app.model.vo.UserVO;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    @Autowired private UserMapper userMapper;
    @Autowired private OpLogMapper opLogMapper;
    @Autowired private MailService mailService;

    @Value("${system.init-data.user-password:123456}")
    private String defaultPassword;

    // 内部静态类封装验证码与过期时间
    private static class CacheEntry {
        String code;
        LocalDateTime expireTime;
        CacheEntry(String code, LocalDateTime expireTime) {
            this.code = code;
            this.expireTime = expireTime;
        }
    }

    private final java.util.Map<String, CacheEntry> codeCache = new java.util.concurrent.ConcurrentHashMap<>();

    private void log(String operator, String action) {
        OpLog log = new OpLog();
        log.setOperator(operator);
        log.setAction(action);
        opLogMapper.insert(log);
    }

    // 接入 UserLoginDTO
    @Transactional(rollbackFor = Exception.class)
    public Result login(UserLoginDTO dto) {
        User dbUser = userMapper.selectOne(new QueryWrapper<User>().eq("username", dto.getUsername()));
        if (dbUser != null && BCrypt.checkpw(dto.getPassword(), dbUser.getPassword())) {
            if (dbUser.getStatus() != null && dbUser.getStatus() == 0) return Result.error("该账号已被冻结停用，请联系管理员");

            StpUtil.login(dbUser.getId());
            log(dbUser.getUsername(), "登录系统");

            UserVO vo = new UserVO();
            BeanUtils.copyProperties(dbUser, vo);

            // 保持原本的数组结构，防止前端崩溃
            return Result.success(Arrays.asList(vo, StpUtil.getTokenValue()));
        }
        return Result.error("账号或密码错误");
    }

    // 接入 PasswordResetDTO，移除分散参数
    @Transactional(rollbackFor = Exception.class)
    public Result resetByEmail(PasswordResetDTO dto) {
        User dbUser = userMapper.selectOne(new QueryWrapper<User>().eq("username", dto.getUsername()));
        if (dbUser == null) return Result.error("查无此账号");

        String email = dbUser.getEmail();
        CacheEntry entry = codeCache.get(email);
        if (entry == null || !entry.code.equals(dto.getCode())) {
            return Result.error("验证码错误，请重新获取");
        }
        if (entry.expireTime.isBefore(LocalDateTime.now())) {
            codeCache.remove(email);
            return Result.error("验证码已过期 (有效期5分钟)，请重新发送");
        }

        dbUser.setPassword(BCrypt.hashpw(dto.getNewPassword(), BCrypt.gensalt()));
        userMapper.updateById(dbUser);
        codeCache.remove(email);
        return Result.success("密码重置成功！");
    }

    // 接入 UserUpdatePasswordDTO，非空验证由 @Validated 拦截
    @Transactional(rollbackFor = Exception.class)
    public Result updatePassword(Long userId, UserUpdatePasswordDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error("账户异常，用户不存在");

        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            return Result.error("原密码验证失败，请重新输入");
        }

        user.setPassword(BCrypt.hashpw(dto.getNewPassword(), BCrypt.gensalt()));
        userMapper.updateById(user);

        log(user.getUsername(), "主动修改了登录密码");
        return Result.success("密码修改成功，请使用新密码重新登录！");
    }

    public List<UserVO> getAllUsers(Long adminId) {
        return userMapper.selectList(null).stream().map(u -> {
            UserVO vo = new UserVO();
            BeanUtils.copyProperties(u, vo);
            vo.setRoleDesc(u.getRole() != null ? u.getRole().getDesc() : "");
            vo.setStatusDesc(u.getStatus() != null && u.getStatus() == 1 ? "正常" : "已停用");
            return vo;
        }).collect(Collectors.toList());
    }

    public UserVO getUserInfo(Long id) {
        User u = userMapper.selectById(id);
        if (u == null) return null;
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(u, vo);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public Result<String> updateProfile(Long userId, UserProfileDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error("用户不存在");

        BeanUtils.copyProperties(dto, user);
        userMapper.updateById(user);
        return Result.success("个人信息已更新");
    }

    public List<OpLog> getRecentLogs() {
        QueryWrapper<OpLog> qw = new QueryWrapper<>();
        qw.orderByDesc("create_time").last("LIMIT 100");
        return opLogMapper.selectList(qw);
    }

    // --- 以下保持原样的管理端运维操作 ---

    public Result addSingleUser(User user, String operator) {
        if (userMapper.selectOne(new QueryWrapper<User>().eq("username", user.getUsername())) != null) {
            return Result.error("账号已存在");
        }
        user.setPassword(BCrypt.hashpw(defaultPassword, BCrypt.gensalt()));
        user.setStatus(1);
        userMapper.insert(user);
        log(operator, "单条新增账号: " + user.getUsername() + " 角色: " + user.getRole());
        return Result.success("账号添加成功，初始密码为 " + defaultPassword);
    }

    @Transactional(rollbackFor = Exception.class)
    public Result toggleStatus(Long userId, String operator) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error("用户不存在");
        user.setStatus(user.getStatus() == 1 ? 0 : 1);
        userMapper.updateById(user);
        log(operator, (user.getStatus() == 1 ? "解冻" : "停用") + "账号: " + user.getUsername());
        return Result.success(user.getStatus() == 1 ? "账号已恢复使用" : "账号已停用");
    }

    public Result activateAccount(Long userId, String newPassword, String email, String realName, String phone) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error("用户不存在");
        user.setPassword(BCrypt.hashpw(newPassword, BCrypt.gensalt()));
        user.setEmail(email);
        user.setRealName(realName);
        user.setPhone(phone);
        userMapper.updateById(user);
        
        try {
            mailService.sendWelcomeMail(email, realName != null ? realName : user.getUsername());
        } catch (Exception e) {
            System.err.println("欢迎邮件发送失败: " + e.getMessage());
        }
        
        return Result.success("账号激活成功！");
    }

    public Result sendResetCode(String username) {
        if (username == null || username.isEmpty()) return Result.error("请输入账号");
        User dbUser = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
        if (dbUser == null) return Result.error("查无此账号，请检查拼写");

        String email = dbUser.getEmail();
        if (email == null || email.isEmpty()) return Result.error("该账号尚未绑定密保邮箱，请联系系统管理员重置");

        String code = String.valueOf(new java.util.Random().nextInt(899999) + 100000);
        mailService.sendVerificationCode(email, code);
        codeCache.put(email, new CacheEntry(code, LocalDateTime.now().plusMinutes(5)));

        String maskedEmail = email.replaceAll("(^[^@]{3}|^[^@]{1,2})(.*)(@.*)", "$1****$3");
        return Result.success("验证码已发送至：" + maskedEmail);
    }

    @Transactional(rollbackFor = Exception.class)
    public Result resetPassword(Long userId, String operator) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error("用户不存在");
        user.setPassword(BCrypt.hashpw("123456", BCrypt.gensalt()));
        userMapper.updateById(user);
        log(operator, "重置了账号密码: " + user.getUsername());
        return Result.success("密码已重置为初始状态：123456");
    }

    // --- 追加：获取全量操作日志（用于数据导出） ---
    public List<OpLog> getAllLogs() {
        QueryWrapper<OpLog> qw = new QueryWrapper<>();
        qw.orderByDesc("create_time");
        return opLogMapper.selectList(qw);
    }

}