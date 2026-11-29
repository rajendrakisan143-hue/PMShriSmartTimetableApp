package com.pmshri.classixalert;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class TimetableData {
    public static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
    public static final String[] STARTS = {"10:15", "11:00", "11:45", "12:30", "13:45", "14:30", "15:15"};
    public static final String[] ENDS = {"11:00", "11:45", "12:30", "13:15", "14:30", "15:15", "16:00"};
    public static final class Entry {
        public int day, period, clazz;
        public String subject, teacher;
        Entry(JSONObject o) throws Exception {
            day=o.getInt("day"); period=o.getInt("period"); clazz=o.getInt("class");
            subject=o.getString("subject"); teacher=o.getString("teacher");
        }
    }
    private static List<Entry> entries;
    private static List<String> teachers;
    public static synchronized void load(Context c) {
        if (entries != null) return;
        entries=new ArrayList<>(); teachers=new ArrayList<>();
        try {
            InputStream in=c.getAssets().open("timetable.json");
            ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n;
            while((n=in.read(b))>0) out.write(b,0,n); in.close();
            JSONObject root=new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            JSONArray ts=root.getJSONArray("teachers");
            for(int i=0;i<ts.length();i++) teachers.add(ts.getString(i));
            JSONArray es=root.getJSONArray("entries");
            for(int i=0;i<es.length();i++) entries.add(new Entry(es.getJSONObject(i)));
        } catch(Exception e) { entries=new ArrayList<>(); teachers=new ArrayList<>(); }
        Collections.sort(entries, Comparator.comparingInt((Entry e)->e.day).thenComparingInt(e->e.period).thenComparingInt(e->e.clazz).thenComparing(e->e.teacher));
    }
    public static List<Entry> all(){ return entries==null?Collections.emptyList():entries; }
    public static List<String> teachers(){ return teachers==null?Collections.emptyList():teachers; }
    public static List<Integer> classes(){ Set<Integer>s=new TreeSet<>(); for(Entry e:all())s.add(e.clazz); return new ArrayList<>(s); }
    public static String subjectName(String s) {
        switch(s.toUpperCase()) {
            case "MATH": return "Mathematics"; case "ENG": return "English"; case "ODIA": return "Odia";
            case "SCI": return "Science"; case "SSC": return "Social Science"; case "HIN": return "Hindi";
            case "SAN": return "Sanskrit"; case "EVS": return "Environmental Studies"; case "PE": return "Physical Education";
            case "ART": return "Art"; case "AUTO": return "Automotive"; case "BFSI": return "Banking, Financial Services and Insurance";
            case "VOC": return "Vocational Education"; case "READ": return "Reading"; case "LIB": return "Library";
            default: return s;
        }
    }
    public static String nice(String s) {
        String[] a=s.toLowerCase().split(" "); StringBuilder b=new StringBuilder();
        for(String x:a){ if(x.isEmpty())continue; if(b.length()>0)b.append(' '); b.append(Character.toUpperCase(x.charAt(0))).append(x.substring(1)); }
        return b.toString();
    }
    public static String ordinal(int n) {
        switch(n){case 1:return "First";case 2:return "Second";case 3:return "Third";case 4:return "Fourth";case 5:return "Fifth";case 6:return "Sixth";default:return "Seventh";}
    }
    public static String classWord(int n) {
        switch(n){case 1:return "One";case 2:return "Two";case 3:return "Three";case 4:return "Four";case 5:return "Five";case 6:return "Six";case 7:return "Seven";case 8:return "Eight";case 9:return "Nine";default:return "Ten";}
    }
    public static String defaultTeacherVoice(String fullName) {
        String[] p=fullName.trim().split("\\s+");
        String first=p.length>0?nice(p[0]):nice(fullName);
        if(fullName.equalsIgnoreCase("RAJENDRA KISHAN")) return "Kishan Sir";
        return first + " Sir";
    }
    private TimetableData(){}
}
