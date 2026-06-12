package app.utils;

import com.alibaba.excel.EasyExcel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ExportUtils {

    /**
     * 统一 Excel 导出引擎 (响应式 ResponseEntity 模式)
     * 免去 Controller 注入 HttpServletResponse 和手动处理异常的繁琐步骤
     *
     * @param data     要导出的数据集合
     * @param clazz    数据对应的 Class 注解类
     * @param fileName 导出的文件名 (不需要带 .xlsx 后缀)
     * @return 完美的 Spring 响应体文件流
     */
    public static <T> ResponseEntity<byte[]> exportExcel(List<T> data, Class<T> clazz, String fileName) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            // 1. 使用 EasyExcel 将数据流式写入内存字节数组
            EasyExcel.write(outputStream, clazz)
                    .sheet("数据表")
                    .doWrite(data);

            // 2. 处理中文文件名在浏览器的乱码问题
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");

            // 3. 组装并返回标准的 ResponseEntity
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=utf-8''" + encodedFileName + ".xlsx")
                    .body(outputStream.toByteArray());
        } catch (Exception e) {
            // 转为运行时异常抛出，会被你的 GlobalExceptionHandler 统一捕捉
            throw new RuntimeException("生成 Excel 报表失败: " + e.getMessage(), e);
        }
    }
}