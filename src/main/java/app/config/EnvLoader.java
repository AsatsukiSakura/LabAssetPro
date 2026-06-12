package app.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@Component
public class EnvLoader implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path envPath = Paths.get(System.getProperty("user.dir"), ".env");

        if (!Files.exists(envPath)) {
            return;
        }

        Map<String, Object> envMap = new HashMap<>();
        try {
            for (String line : Files.readAllLines(envPath)) {
                line = line.trim();
                // 跳过空行和注释
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                // 移除 export 前缀（兼容 bash 风格的 .env）
                if (line.startsWith("export ")) {
                    line = line.substring(7).trim();
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx > 0) {
                    String key = line.substring(0, eqIdx).trim();
                    String value = line.substring(eqIdx + 1).trim();
                    // 移除值两端的引号
                    if ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    envMap.put(key, value);
                }
            }
        } catch (IOException e) {
            // .env 文件读取失败时不阻止应用启动
            System.out.println(">>> [系统提示] .env 文件读取失败，将使用默认配置: " + e.getMessage());
            return;
        }

        MutablePropertySources sources = environment.getPropertySources();
        sources.addFirst(new MapPropertySource("dotenv", envMap));
    }
}
