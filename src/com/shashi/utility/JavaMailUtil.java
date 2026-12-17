package com.shashi.utility;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathRequest;
import software.amazon.awssdk.services.ssm.model.GetParametersByPathResponse;
import software.amazon.awssdk.services.ssm.model.Parameter;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class JavaMailUtil {
	private static SsmClient ssmClient;

	private static synchronized SsmClient ssm() {
		if (ssmClient == null) {
			ssmClient = SsmClient.create();
		}
		return ssmClient;
	}

	// the mailer settings live in AWS Systems Manager Parameter Store under APP_PARAMETER_PATH
	private static Map<String, String> readMailerSettings() throws MessagingException {
		String path = System.getenv("APP_PARAMETER_PATH");
		if (path == null || path.trim().isEmpty()) {
			throw new MessagingException("APP_PARAMETER_PATH is not set");
		}
		if (!path.endsWith("/")) {
			path = path + "/";
		}
		Map<String, String> settings = new HashMap<String, String>();
		try {
			GetParametersByPathRequest request = GetParametersByPathRequest.builder().path(path).recursive(true)
					.withDecryption(true).build();
			for (GetParametersByPathResponse page : ssm().getParametersByPathPaginator(request)) {
				for (Parameter parameter : page.parameters()) {
					String name = parameter.name();
					if (name.startsWith(path)) {
						name = name.substring(path.length());
					}
					settings.put(name, parameter.value());
				}
			}
		} catch (SdkException e) {
			throw new MessagingException("Could not read the mailer settings from Parameter Store", e);
		}
		return settings;
	}

	private static String requireSetting(Map<String, String> settings, String key) throws MessagingException {
		String value = settings.get(key);
		if (value == null) {
			throw new MessagingException("Missing mailer setting " + key + " in Parameter Store");
		}
		return value;
	}

	public static void sendMail(String recipientMailId) throws MessagingException {

		System.out.println("Preparing to send Mail");
		Properties properties = new Properties();
		String host = "smtp.gmail.com";
		properties.put("mail.smtp.host", host);
		properties.put("mail.transport.protocol", "smtp");
		properties.put("mail.smtp.auth", "true");
		properties.put("mail.smtp.starttls.enable", "true");
		properties.put("mail.smtp.port", "587");

		Map<String, String> mailerSettings = readMailerSettings();

		String emailId = requireSetting(mailerSettings, "mailer.email");
		String passWord = requireSetting(mailerSettings, "mailer.password");

		properties.put("mail.user", emailId);
		properties.put("mail.password", passWord);

		Session session = Session.getInstance(properties, new Authenticator() {

			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(emailId, passWord);
			}

		});

		Message message = prepareMessage(session, emailId, recipientMailId);

		Transport.send(message);

		System.out.println("Message Sent Successfully!");

	}

	private static Message prepareMessage(Session session, String myAccountEmail, String recipientEmail) {

		try {

			Message message = new MimeMessage(session);

			message.setFrom(new InternetAddress(myAccountEmail));
			message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipientEmail));
			message.setSubject("Welcome to Ellison Electronics");
			message.setText("Hey! " + recipientEmail + ", Thanks  for Signing Up with us!");
			return message;

		} catch (Exception exception) {
			Logger.getLogger(JavaMailUtil.class.getName()).log(Level.SEVERE, null, exception);
		}
		return null;

	}

	protected static void sendMail(String recipient, String subject, String htmlTextMessage) throws MessagingException {

		System.out.println("Preparing to send Mail");
		Properties properties = new Properties();
		String host = "smtp.gmail.com";
		properties.put("mail.smtp.host", host);
		properties.put("mail.transport.protocol", "smtp");
		properties.put("mail.smtp.auth", "true");
		properties.put("mail.smtp.starttls.enable", "true");
		properties.put("mail.smtp.port", "587");

		Map<String, String> mailerSettings = readMailerSettings();

		String emailId = requireSetting(mailerSettings, "mailer.email");
		String passWord = requireSetting(mailerSettings, "mailer.password");

		properties.put("mail.user", emailId);
		properties.put("mail.password", passWord);

		Session session = Session.getInstance(properties, new Authenticator() {

			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(emailId, passWord);
			}

		});

		Message message = prepareMessage(session, emailId, recipient, subject, htmlTextMessage);

		Transport.send(message);

		System.out.println("Message Sent Successfully!");

	}

	private static Message prepareMessage(Session session, String myAccountEmail, String recipientEmail, String subject,
			String htmlTextMessage) {

		try {

			Message message = new MimeMessage(session);

			message.setFrom(new InternetAddress(myAccountEmail));
			message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipientEmail));
			message.setSubject(subject);
			message.setContent(htmlTextMessage, "text/html");
			return message;

		} catch (Exception exception) {
			Logger.getLogger(JavaMailUtil.class.getName()).log(Level.SEVERE, null, exception);
		}
		return null;

	}
}
