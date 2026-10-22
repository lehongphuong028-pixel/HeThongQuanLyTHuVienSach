package com.library.common.model;

import java.io.Serializable;

/**
 * Lớp đại diện cho một sinh viên / độc giả trong hệ thống thư viện.
 * Khớp với bảng SinhVien trong CSDL và implements Serializable để truyền qua RMI.
 */
public class Student implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;          // Mã số sinh viên (MSSV): 2380602628, SV001...
    private String fullName;    // Họ và tên
    private String email;       // Email
    private String phone;       // Số điện thoại
    private String className;   // Lớp / Chuyên ngành: CNTT-K22, CNTT-K23...
    private String status;      // Trạng thái: ACTIVE, SUSPENDED...

    public Student() {
    }

    public Student(String id, String fullName, String email, String phone, String className) {
        this(id, fullName, email, phone, className, "ACTIVE");
    }

    public Student(String id, String fullName, String email, String phone, String className, String status) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.className = className;
        this.status = (status != null) ? status : "ACTIVE";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return String.format("%s - %s (%s)", id, fullName, className != null ? className : "");
    }
}
