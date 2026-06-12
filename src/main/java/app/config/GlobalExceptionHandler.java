package app.config;

import app.common.Result;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotLoginException.class)
    public Result<String> handleNotLoginException(NotLoginException e) {
        return Result.error(Result.UNAUTHORIZED, "登录凭证已过期或无效，请重新登录");
    }

    @ExceptionHandler(NotRoleException.class)
    public Result<String> handleNotRoleException(NotRoleException e) {
        try {
            if (StpUtil.isLogin() && StpUtil.getRoleList().contains("UNACTIVATED")) {
                return Result.error(Result.FORBIDDEN, "账号尚未激活：请先绑定密保邮箱完成激活");
            }
        } catch (Exception ignored) {}
        return Result.error(Result.FORBIDDEN, "越权操作：您的权限不足");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<String> handleValidationException(MethodArgumentNotValidException e) {
        String errorMsg = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return Result.error(Result.BAD_REQUEST, errorMsg);
    }

    @ExceptionHandler(Exception.class)
    public Result<String> handleException(Exception e) {
        return Result.error("系统繁忙：" + e.getMessage());
    }
}
