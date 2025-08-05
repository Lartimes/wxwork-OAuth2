/*
 *
 *  * Copyright (c) 2025 - 2025 Lartimes
 *  * 保留所有权利。
 *  *
 *  * 本代码为个人开发成果，可用于非商业用途的学习和参考，
 *  * 未经本人许可，禁止用于商业项目或二次分发。
 *  * 联系方式:  Larimes2004@163.com
 *  * 个人主页:  https://github.com/Lartimes
 *
 */

package com.qwei.auth.bean;

import java.io.Serializable;

public class QwOauth2UserInfo implements Serializable {

    private String corpId;
    private String userId;
    private String userName;
    private String department;
    private Integer gender;
    private String avatar;
    private String qrCode;
    private String openUserid; //openid/open_userid

    public QwOauth2UserInfo() {
    }

    public String getCorpId() {
        return corpId;
    }

    public QwOauth2UserInfo setCorpId(String corpId) {
        this.corpId = corpId;
        return this;
    }

    public String getUserId() {
        return userId;
    }

    public QwOauth2UserInfo setUserId(String userId) {
        this.userId = userId;
        return this;
    }

    public String getUserName() {
        return userName;
    }

    public QwOauth2UserInfo setUserName(String userName) {
        this.userName = userName;
        return this;
    }

    public String getDepartment() {
        return department;
    }

    public QwOauth2UserInfo setDepartment(String department) {
        this.department = department;
        return this;
    }

    public Integer getGender() {
        return gender;
    }

    public QwOauth2UserInfo setGender(Integer gender) {
        this.gender = gender;
        return this;
    }

    public String getAvatar() {
        return avatar;
    }

    public QwOauth2UserInfo setAvatar(String avatar) {
        this.avatar = avatar;
        return this;
    }

    public String getQrCode() {
        return qrCode;
    }

    public QwOauth2UserInfo setQrCode(String qrCode) {
        this.qrCode = qrCode;
        return this;
    }

    public String getOpenUserid() {
        return openUserid;
    }

    public QwOauth2UserInfo setOpenUserid(String openUserid) {
        this.openUserid = openUserid;
        return this;
    }
}
