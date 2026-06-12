package app.controller;

import app.common.Result;
import cn.dev33.satoken.annotation.SaCheckLogin;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/file")
@CrossOrigin
public class FileController {

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(".jpg", ".jpeg", ".png", ".gif", ".webp");

    @PostMapping("/upload")
    @SaCheckLogin
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.error("文件不能为空");
        try {
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || !originalFilename.contains(".")) {
                return Result.error("文件格式不合法：缺少后缀名");
            }

            String ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            if (!ALLOWED_EXTENSIONS.contains(ext)) {
                return Result.error("安全风控拦截：仅允许上传图片文件 (jpg, png, gif, webp)！");
            }

            String uploadDir = System.getProperty("user.dir") + java.io.File.separator + "uploads" + java.io.File.separator;
            File dir = new File(uploadDir);
            if (!dir.exists()) dir.mkdirs();

            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            file.transferTo(new File(dir, fileName));

            Result<String> res = new Result<>();
            res.setCode(200);
            res.setMsg("上传成功");
            res.setData("/uploads/" + fileName);
            return res;

        } catch (IOException e) {
            return Result.error("文件上传失败：" + e.getMessage());
        }
    }
}