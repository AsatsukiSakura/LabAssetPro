package app.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${system.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${system.mail.username:}")
    private String mailUsername;

    @Value("${system.mail.from:科研仪器协作管理系统}")
    private String mailFrom;

    @Value("${system.mail.subject-prefix:[设备管理系统]}")
    private String subjectPrefix;

    public void sendMail(String to, String subject, String content) {
        if (!mailEnabled) {
            System.out.println("\n====== [模拟邮件网关] ======\n📩 收件人: " + to + "\n📝 主题: " + subjectPrefix + subject + "\n📄 内容:\n" + content + "\n===========================\n");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom + " <" + mailUsername + ">");
            message.setTo(to);
            message.setSubject(subjectPrefix + subject);
            message.setText(content);
            mailSender.send(message);
            System.out.println("邮件发送成功: " + to);
        } catch (Exception e) {
            System.err.println("邮件发送失败: " + e.getMessage());
        }
    }

    public void sendVerificationCode(String to, String code) {
        String subject = "密码重置验证码";
        String content = "您好！\n\n" +
                "您正在申请重置科研仪器协作管理系统的密码。\n\n" +
                "您的验证码是：" + code + "\n\n" +
                "该验证码有效期为5分钟，请尽快使用。\n\n" +
                "如果这不是您本人的操作，请忽略此邮件。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendWelcomeMail(String to, String username) {
        String subject = "账号激活成功";
        String content = "您好 " + username + "！\n\n" +
                "恭喜您成功激活科研仪器协作管理系统账号！\n\n" +
                "现在您可以使用系统的各项功能了。\n\n" +
                "如有问题，请联系系统管理员。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendBorrowRequestNotification(String to, String deviceName, String borrowerName, String startDate, String endDate, String reason) {
        String subject = "新的设备借用请求待审批";
        String content = "您好！\n\n" +
                "您收到一条新的设备借用请求：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "👤 借用人：" + borrowerName + "\n" +
                "📅 借用时间：" + startDate + " 至 " + endDate + "\n" +
                "📝 借用理由：" + (reason != null ? reason : "无") + "\n\n" +
                "请尽快登录系统进行审批。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendBorrowRejectedNotification(String to, String deviceName, String rejectReason) {
        String subject = "您的借用请求被婉拒";
        String content = "您好！\n\n" +
                "很抱歉，您的设备借用请求被婉拒：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📝 婉拒理由：" + (rejectReason != null ? rejectReason : "无") + "\n\n" +
                "如有疑问，请联系出借方。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendBorrowApprovedNotification(String to, String deviceName, boolean isFuture) {
        String subject = "借用请求已获批";
        String content = "您好！\n\n" +
                "恭喜！您的设备借用请求已通过资产处终审：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📌 状态：" + (isFuture ? "已进入【待起租】状态，系统将在起租日自动流转" : "设备已正式进入共享状态") + "\n\n" +
                "请按照约定时间使用设备。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendBorrowAssetRejectedNotification(String to, String deviceName, String rejectReason) {
        String subject = "借用请求被资产处驳回";
        String content = "您好！\n\n" +
                "很抱歉，您的借用请求被资产处驳回：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📝 驳回原因：" + (rejectReason != null ? rejectReason : "无") + "\n\n" +
                "如有疑问，请联系资产处。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendRenewRequestNotification(String to, String deviceName, String newEndDate, String reason) {
        String subject = "设备续借请求待审批";
        String content = "您好！\n\n" +
                "您收到一条设备续借请求：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📅 申请延期至：" + newEndDate + "\n" +
                "📝 续借理由：" + (reason != null ? reason : "无") + "\n\n" +
                "请尽快登录系统进行审批。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendRenewApprovedNotification(String to, String deviceName, String newEndDate) {
        String subject = "续借申请已同意";
        String content = "您好！\n\n" +
                "您的续借申请已被同意：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📅 新的归还日期：" + newEndDate + "\n\n" +
                "请按时归还设备。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendRenewRejectedNotification(String to, String deviceName, String rejectReason) {
        String subject = "续借申请被婉拒";
        String content = "您好！\n\n" +
                "很抱歉，您的续借申请被婉拒：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📝 婉拒理由：" + (rejectReason != null ? rejectReason : "无") + "\n\n" +
                "请按时归还设备。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendOverdueNotification(String to, String deviceName, String dueDate, int pointsDeducted) {
        String subject = "⚠️ 设备借用已逾期";
        String content = "您好！\n\n" +
                "⚠️ 您借用的设备已逾期：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📅 应还日期：" + dueDate + "\n" +
                "💳 信用积分：已扣除 " + pointsDeducted + " 分\n\n" +
                "请尽快归还设备，逾期时间越长，扣分越多！\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendReturnedNotification(String to, String deviceName) {
        String subject = "设备已成功归还";
        String content = "您好！\n\n" +
                "您借用的设备已被出借方确认收回：\n\n" +
                "📦 设备名称：" + deviceName + "\n\n" +
                "感谢您的配合！\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendLossReportedNotification(String to, String deviceName, int pointsDeducted) {
        String subject = "⚠️ 设备已申报遗失";
        String content = "您好！\n\n" +
                "⚠️ 您借用的设备已被申报遗失：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "💳 信用积分：已扣除 " + pointsDeducted + " 分\n\n" +
                "请配合资产处进行后续处理。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendDeviceStartedNotification(String to, String deviceName, String startDate) {
        String subject = "设备借用已开始";
        String content = "您好！\n\n" +
                "您预约的设备借用已开始：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📅 开始时间：" + startDate + "\n\n" +
                "请按时使用设备。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendApplicationWithdrawnNotification(String to, String deviceName, String applicantName, String type) {
        String subject = type + "申请已被撤回";
        String content = "您好！\n\n" +
                "一则待审批的" + type + "申请已被借用人撤回：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "👤 申请人：" + applicantName + "\n\n" +
                "该申请已自动失效，无需再处理。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendDamageReportedNotification(String to, String deviceName, String reporterName) {
        String subject = "设备损坏申报通知";
        String content = "您好！\n\n" +
                "有一条设备损坏申报：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "👤 申报人：" + reporterName + "\n\n" +
                "请关注并联系相关人员处理。\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }

    public void sendCompensationResolvedNotification(String to, String deviceName, int status) {
        String subject = status == 1 ? "赔偿结案通知" : "赔偿已豁免";
        String statusText = status == 1 ? "已结案，请保持良好信用记录" : "已豁免，感谢配合处理";
        String content = "您好！\n\n" +
                "您参与的设备赔偿案件已更新：\n\n" +
                "📦 设备名称：" + deviceName + "\n" +
                "📌 处理结果：" + statusText + "\n\n" +
                "此致\n" +
                "科研仪器协作管理系统";
        sendMail(to, subject, content);
    }
}
