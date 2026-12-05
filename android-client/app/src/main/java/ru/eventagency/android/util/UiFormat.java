package ru.eventagency.android.util;

public final class UiFormat {
 private UiFormat(){}
 public static boolean validPassword(String value){return value!=null&&value.length()>=12&&value.length()<=100;}
 public static String status(String code){if(code==null)return "Не указан";switch(code.toUpperCase()){case "PLANNED":return "Запланировано";case "IN_PROGRESS":return "В работе";case "COMPLETED":return "Завершено";case "CANCELLED":return "Отменено";default:return code;}}
 public static boolean validEventTitle(String title){return title!=null&&!title.trim().isEmpty()&&title.trim().length()<=160;}
}
