# 项目 3：结构化输出解析器 - Java Model 类设计

---

## 一、项目结构

```
src/main/java/com/structuredoutput/
├── StructuredoutputApplication.java
├── config/
│   └── AppConfig.java
├── model/
│   ├── entity/
│   │   ├── StructuredoutputMain.java       # 业务主实体
│   │   ├── StructuredoutputHistory.java    # 历史记录
│   │   └── StructuredoutputConfig.java     # 配置
│   ├── dto/
│   │   ├── request/
│   │   │   ├── CreateRequest.java
│   │   │   ├── UpdateRequest.java
│   │   │   └── QueryRequest.java
│   │   └── response/
│   │       ├── DetailResponse.java
│   │       ├── ListResponse.java
│   │       └── StatsResponse.java
│   └── enums/
│       ├── StatusEnum.java
│       └── ResultTypeEnum.java
├── repository/
├── service/
├── controller/
└── common/
```

---

## 二、实体类（Entity）

### 2.1 业务主实体

```java
package com.structuredoutput.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * 业务主实体 - 结构化输出解析器
 * 核心知识点：JSON Schema、output_parser、Structured Output
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("structured_output_main")
public class StructuredoutputMain {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 唯一标识 UUID */
    private String uuid;

    /** 业务名称 */
    private String name;

    /** 业务内容 */
    private String content;

    /** 业务参数（JSON） */
    private String params;

    /** 处理结果 */
    private String result;

    /** 状态 */
    private String status;

    /** 关联用户ID */
    private Long userId;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /** 删除时间（软删除） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deletedAt;
}
```

### 2.2 历史记录实体

```java
package com.structuredoutput.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * 历史记录实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("structured_output_history")
public class StructuredoutputHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 主记录ID */
    private Long mainId;

    /** 操作类型 */
    private String actionType;

    /** 操作前状态 */
    private String beforeStatus;

    /** 操作后状态 */
    private String afterStatus;

    /** 操作描述 */
    private String description;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
```

### 2.3 配置实体

```java
package com.structuredoutput.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

/**
 * 配置实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("structured_output_config")
public class StructuredoutputConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 配置Key */
    private String configKey;

    /** 配置Value（JSON） */
    private String configValue;

    /** 备注 */
    private String remark;
}
```

---

## 三、DTO 类

### 3.1 请求 DTO

#### CreateRequest

```java
package com.structuredoutput.model.dto.request;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 创建请求 DTO
 */
@Data
public class CreateRequest {

    /** 名称 */
    @NotBlank(message = "名称不能为空")
    @Size(max = 100, message = "名称长度不能超过 100")
    private String name;

    /** 内容 */
    @NotBlank(message = "内容不能为空")
    private String content;

    /** 业务参数 */
    private Object params;
}
```

#### UpdateRequest

```java
package com.structuredoutput.model.dto.request;

import lombok.Data;

/**
 * 更新请求 DTO
 */
@Data
public class UpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 名称 */
    private String name;

    /** 业务参数 */
    private Object params;
}
```

#### QueryRequest

```java
package com.structuredoutput.model.dto.request;

import lombok.Data;

/**
 * 查询请求 DTO
 */
@Data
public class QueryRequest {

    /** 页码 */
    private Integer page = 1;

    /** 每页大小 */
    private Integer size = 20;

    /** 关键词 */
    private String keyword;

    /** 状态 */
    private String status;
}
```

### 3.2 响应 DTO

#### DetailResponse

```java
package com.structuredoutput.model.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 详情响应 DTO
 */
@Data
public class DetailResponse {

    private Long id;
    private String uuid;
    private String name;
    private String content;
    private String params;
    private String result;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### ListResponse

```java
package com.structuredoutput.model.dto.response;

import lombok.Data;
import java.util.List;

/**
 * 列表响应 DTO
 */
@Data
public class ListResponse {

    /** 总数 */
    private Long total;

    /** 当前页数据 */
    private List<DetailResponse> list;
}
```

#### StatsResponse

```java
package com.structuredoutput.model.dto.response;

import lombok.Data;

/**
 * 统计响应 DTO
 */
@Data
public class StatsResponse {

    /** 总数 */
    private Long totalCount;

    /** 成功数 */
    private Long successCount;

    /** 失败数 */
    private Long errorCount;

    /** 成功率 */
    private Double successRate;

    /** 平均延迟（毫秒） */
    private Long avgLatencyMs;
}
```

---

## 四、枚举类

### 4.1 StatusEnum

```java
package com.structuredoutput.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum StatusEnum {

    PENDING("PENDING", "待处理"),
    PROCESSING("PROCESSING", "处理中"),
    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String desc;
}
```

### 4.2 ResultTypeEnum

```java
package com.structuredoutput.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultTypeEnum {

    JSON("JSON", "JSON 格式"),
    TEXT("TEXT", "文本格式"),
    TABLE("TABLE", "表格格式");

    private final String code;
    private final String desc;
}
```

---

## 五、公共类

### 5.1 Result 统一响应

```java
package com.structuredoutput.common;

import lombok.Data;

@Data
public class Result<T> {

    private Integer code;
    private String message;
    private T data;
    private String requestId;
    private Long timestamp;

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(0);
        r.setMessage("success");
        r.setData(data);
        return r;
    }

    public static <T> Result<T> error(Integer code, String message) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMessage(message);
        return r;
    }
}
```

### 5.2 ResultCode 错误码

```java
package com.structuredoutput.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(0, "success"),
    PARAM_ERROR(40001, "参数错误"),
    UNAUTHORIZED(40101, "未认证"),
    FORBIDDEN(40301, "无权限"),
    NOT_FOUND(40401, "资源不存在"),
    INTERNAL_ERROR(50001, "服务器内部错误");

    private final Integer code;
    private final String message;
}
```

---

## 六、Mapper 接口

```java
package com.structuredoutput.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.structuredoutput.model.entity.StructuredoutputMain;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StructuredoutputMainMapper extends BaseMapper<StructuredoutputMain> {
}
```
