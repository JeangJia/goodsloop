package com.jeang.glserver.handler;

import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.result.Result;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.sql.SQLIntegrityConstraintViolationException;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 业务异常
     */
    @ExceptionHandler(BaseException.class)
    public Result<String> exceptionHandler(BaseException ex) {
        log.warn("业务异常：{}", ex.getMessage());
        return Result.error(ex.getMessage());
    }

    /**
     * @RequestBody 参数校验失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<String> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        FieldError fieldError = ex.getBindingResult().getFieldError();
        String msg = fieldError == null ? MessageConstant.PARAM_ERROR : fieldError.getDefaultMessage();
        log.warn("参数校验失败：{}", msg);
        return Result.error(msg);
    }

    /**
     * 表单/查询参数绑定校验失败
     */
    @ExceptionHandler(BindException.class)
    public Result<String> handleBindException(BindException ex) {
        FieldError fieldError = ex.getBindingResult().getFieldError();
        String msg = fieldError == null ? MessageConstant.PARAM_ERROR : fieldError.getDefaultMessage();
        log.warn("参数绑定失败：{}", msg);
        return Result.error(msg);
    }

    /**
     * 方法参数约束校验失败
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<String> handleConstraintViolation(ConstraintViolationException ex) {
        String msg = ex.getConstraintViolations().stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse(MessageConstant.PARAM_ERROR);
        log.warn("参数校验失败：{}", msg);
        return Result.error(msg);
    }

    /**
     * 参数缺失、类型不匹配、JSON 解析失败
     */
    @ExceptionHandler({MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    public Result<String> handleBadRequest(Exception ex) {
        log.warn("请求参数不合法：{}", ex.getMessage());
        return Result.error(MessageConstant.PARAM_ERROR);
    }

    /**
     * 唯一键冲突（如用户名重复）
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<String> handleDuplicateKey(DuplicateKeyException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        log.warn("唯一键冲突：{}", message);
        if (message.contains("uk_username")) {
            return Result.error(MessageConstant.USERNAME_EXISTS);
        }
        if (message.contains("uk_name")) {
            return Result.error("分类名称已存在");
        }
        if (message.contains("uk_id_card")) {
            return Result.error(MessageConstant.ID_CARD_EXISTS);
        }
        return Result.error("数据已存在，请勿重复提交");
    }

    /**
     * 外键等数据完整性约束冲突
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<String> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("数据完整性约束冲突：{}", ex.getMessage());
        return Result.error(MessageConstant.DATA_REFERENCED);
    }

    /**
     * SQL 完整性约束异常
     */
    @ExceptionHandler(SQLIntegrityConstraintViolationException.class)
    public Result<String> handleSqlIntegrity(SQLIntegrityConstraintViolationException ex) {
        String msg = ex.getMessage();
        if (msg != null && msg.contains("Duplicate entry")) {
            String[] parts = msg.split(" ");
            if (parts.length > 2) {
                return Result.error(parts[2] + " 已存在");
            }
            return Result.error("数据已存在");
        }
        log.error("数据库约束异常：{}", msg);
        return Result.error(MessageConstant.UNKNOWN_ERROR);
    }

    /**
     * 上传文件超出限制
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<String> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        log.warn("上传文件过大：{}", ex.getMessage());
        return Result.error(MessageConstant.UPLOAD_FILE_TOO_LARGE);
    }

    /**
     * 兜底异常
     */
    @ExceptionHandler(Exception.class)
    public Result<String> handleException(Exception ex) {
        log.error("系统异常", ex);
        return Result.error(MessageConstant.UNKNOWN_ERROR);
    }
}
