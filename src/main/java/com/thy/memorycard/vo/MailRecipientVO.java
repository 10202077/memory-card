package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

/** 邮件收件人：今天有到期提醒且邮箱非空的用户。 */
@Getter
@Setter
public class MailRecipientVO {
    private Long userId;
    private String email;
}
