package com.example.ssechat.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class WeatherTool {

    private final RestTemplate restTemplate = new RestTemplate();

    @Tool("查询指定城市的实时天气")
    public String queryWeather(@P("城市名称，如：上海") String city) {
        try {
            String encoded = URLEncoder.encode(city, StandardCharsets.UTF_8);
            String url = "https://wttr.in/" + encoded + "?format=3&lang=zh";
            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "curl/7.0");
            String result = restTemplate.exchange(url, HttpMethod.GET,
                    new HttpEntity<>(headers), String.class).getBody();
            if (result == null) return city + "：查询无结果";
            return URLDecoder.decode(result.trim(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return city + "：天气查询失败（" + e.getMessage() + "）";
        }
    }
}
