package com.library.common.model;

import java.io.Serializable;

/**
 * Lớp đóng gói kết quả phản hồi từ RMI Server về Client.
 * Implements Serializable để truyền đối tượng qua mạng.
 *
 * @param <T> Kiểu dữ liệu trả về kèm theo (Book, BorrowRecord, v.v.)
 */
public class ServiceResponse<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean success;
    private String message;
    private T data;

    public ServiceResponse() {
    }

    public ServiceResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static <T> ServiceResponse<T> success(String message, T data) {
        return new ServiceResponse<>(true, message, data);
    }

    public static <T> ServiceResponse<T> success(String message) {
        return new ServiceResponse<>(true, message, null);
    }

    public static <T> ServiceResponse<T> failure(String message) {
        return new ServiceResponse<>(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "ServiceResponse{" +
                "success=" + success +
                ", message='" + message + '\'' +
                ", data=" + data +
                '}';
    }
}
