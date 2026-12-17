package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class WeatherTool implements Tool {

    private static final Logger log = LoggerFactory.getLogger(WeatherTool.class);

    private final WebClient geoClient;
    private final WebClient weatherClient;
    private final WebClient openMeteoGeoClient;
    private final WebClient openMeteoWeatherClient;
    private final ObjectMapper mapper;
    private final String apiKey;
    private final boolean hasApiKey;

    public WeatherTool(ObjectMapper mapper, @Value("${weather.qweather.api-key:}") String apiKey) {
        this.mapper = mapper;
        this.apiKey = apiKey;
        this.hasApiKey = apiKey != null && !apiKey.isBlank();
        this.geoClient = WebClient.builder()
                .baseUrl("https://geoapi.qweather.com")
                .build();
        this.weatherClient = WebClient.builder()
                .baseUrl("https://devapi.qweather.com")
                .build();
        this.openMeteoGeoClient = WebClient.create("https://geocoding-api.open-meteo.com");
        this.openMeteoWeatherClient = WebClient.create("https://api.open-meteo.com");
    }

    @Override
    public String name() { return "get_weather"; }

    @Override
    public String description() { return "查询指定城市的实时天气信息，返回温度、天气状况、湿度、风速等真实数据"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "city", Map.of("type", "string", "description", "城市名称，中文或英文均可，例如：北京、上海、Yueyang")
        ));
        schema.put("required", List.of("city"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String city = (String) args.get("city");
        if (city == null || city.isBlank()) {
            return ToolResult.fail("城市名不能为空", "请指定一个城市名称");
        }

        // If no API key configured, fall back to Open-Meteo
        if (!hasApiKey) {
            return openMeteoFallback(city);
        }

        try {
            // Step 1: 和风天气城市搜索
            String encoded = java.net.URLEncoder.encode(city, "UTF-8").replace("+", "%20");
            java.net.URI geoUri = new java.net.URI(
                    "https://geoapi.qweather.com/v2/city/lookup?location=" + encoded + "&key=" + apiKey);
            String geoResp = geoClient.get().uri(geoUri).retrieve().bodyToMono(String.class).block();

            // 检查响应是否为空
            if (geoResp == null || geoResp.isBlank()) {
                return openMeteoFallback(city);
            }

            JsonNode geoRoot = mapper.readTree(geoResp);

            // 检查 code 字段是否存在且为 200
            JsonNode codeNode = geoRoot.get("code");
            if (codeNode == null || !"200".equals(codeNode.asText())) {
                return openMeteoFallback(city);
            }

            JsonNode locationNode = geoRoot.get("location");
            if (locationNode == null || !locationNode.isArray() || locationNode.isEmpty()) {
                return openMeteoFallback(city);
            }

            JsonNode location = locationNode.get(0);
            String cityId = location.get("id").asText();
            String cityName = location.has("name") ? location.get("name").asText() : city;
            String adm1 = location.has("adm1") ? location.get("adm1").asText() : "";
            String adm2 = location.has("adm2") ? location.get("adm2").asText() : "";

            // Step 2: 实时天气
            String weatherUrl = "/v7/weather/now?location=" + cityId + "&key=" + apiKey;
            String weatherResp = weatherClient.get().uri(weatherUrl).retrieve().bodyToMono(String.class).block();

            if (weatherResp == null || weatherResp.isBlank()) {
                return openMeteoFallback(city);
            }

            JsonNode weatherRoot = mapper.readTree(weatherResp);
            JsonNode nowNode = weatherRoot.get("now");
            if (nowNode == null) {
                return openMeteoFallback(city);
            }

            String condition = nowNode.get("text").asText();
            double temp = nowNode.get("temp").asDouble();
            double feelsLike = nowNode.get("feelsLike").asDouble();
            int humidity = nowNode.get("humidity").asInt();
            String windDir = nowNode.get("windDir").asText();
            double windSpeed = nowNode.get("windScale").asDouble();

            String locationStr = cityName;
            if (!adm2.isEmpty() && !adm2.equals(cityName)) locationStr += adm2;
            if (!adm1.isEmpty()) locationStr += "，" + adm1;

            String displayText = String.format(
                    "%s 实时天气：%s，温度 %.1f°C（体感 %.1f°C），湿度 %d%%，%s风 %.0f 级",
                    locationStr, condition, temp, feelsLike, humidity, windDir, windSpeed);

            return ToolResult.ok(displayText, displayText);

        } catch (Exception e) {
            return openMeteoFallback(city);
        }
    }

    private ToolResult openMeteoFallback(String city) {
        try {
            String encoded = java.net.URLEncoder.encode(city, "UTF-8").replace("+", "%20");
            java.net.URI geoUri = new java.net.URI(
                    "https://geocoding-api.open-meteo.com/v1/search?name=" + encoded + "&count=1&language=zh&format=json");
            log.info("Open-Meteo 请求URL: {}", geoUri);
            String geoResp = openMeteoGeoClient.get().uri(geoUri).retrieve().bodyToMono(String.class).block();
            log.info("Open-Meteo 响应: {}", geoResp);
            JsonNode geoRoot = mapper.readTree(geoResp);
            JsonNode results = geoRoot.get("results");
            if (results == null || results.isEmpty()) return ToolResult.fail("未找到城市", "找不到该城市");

            JsonNode loc = results.get(0);
            String weatherUrl = String.format("/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&forecast_days=1",
                    loc.get("latitude").asDouble(), loc.get("longitude").asDouble());
            String wxResp = openMeteoWeatherClient.get().uri(weatherUrl).retrieve().bodyToMono(String.class).block();
            JsonNode current = mapper.readTree(wxResp).get("current");

            int code = current.get("weather_code").asInt();
            String cond = switch (code) { case 0 -> "晴"; case 1,2,3 -> "多云"; case 45,48 -> "雾"; case 51,53,55 -> "毛毛雨"; case 61,63,65 -> "雨"; case 71,73,75 -> "雪"; case 80,81,82 -> "阵雨"; case 95,96,99 -> "雷暴"; default -> "阴"; };
            String text = String.format("%s 天气：%s，%.1f°C，湿度 %d%%，风速 %.1f km/h（数据源: Open-Meteo）",
                    loc.get("name").asText(), cond, current.get("temperature_2m").asDouble(),
                    current.get("relative_humidity_2m").asInt(), current.get("wind_speed_10m").asDouble());
            return ToolResult.ok(text, text);
        } catch (Exception e) {
            return ToolResult.fail("天气查询失败", "天气服务暂不可用，请稍后再试");
        }
    }
}
