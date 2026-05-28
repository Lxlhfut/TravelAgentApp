package com.example.travelagent;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class FavoritesManager {
    private static final String PREF_NAME = "favorites";
    private static final String KEY_FAVORITES = "favorite_list";
    private SharedPreferences prefs;

    public FavoritesManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public List<FavoriteItem> getFavorites() {
        List<FavoriteItem> list = new ArrayList<>();
        String jsonStr = prefs.getString(KEY_FAVORITES, "[]");
        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                FavoriteItem item = new FavoriteItem();
                item.destination = obj.optString("destination");
                item.days = obj.optInt("days");
                item.date = obj.optString("date");
                item.planJson = obj.optString("planJson");
                item.timestamp = obj.optLong("timestamp");
                list.add(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public void addFavorite(FavoriteItem item) {
        List<FavoriteItem> list = getFavorites();
        // 避免重复：若已有相同的planJson则不再添加
        for (FavoriteItem f : list) {
            if (f.planJson != null && f.planJson.equals(item.planJson)) {
                return;
            }
        }
        list.add(0, item);
        // 最多保存20条
        if (list.size() > 20) {
            list = list.subList(0, 20);
        }
        saveList(list);
    }

    public void removeFavorite(int index) {
        List<FavoriteItem> list = getFavorites();
        if (index >= 0 && index < list.size()) {
            list.remove(index);
            saveList(list);
        }
    }

    public void clearAll() {
        prefs.edit().remove(KEY_FAVORITES).apply();
    }

    private void saveList(List<FavoriteItem> list) {
        try {
            JSONArray arr = new JSONArray();
            for (FavoriteItem item : list) {
                JSONObject obj = new JSONObject();
                obj.put("destination", item.destination);
                obj.put("days", item.days);
                obj.put("date", item.date);
                obj.put("planJson", item.planJson);
                obj.put("timestamp", item.timestamp);
                arr.put(obj);
            }
            prefs.edit().putString(KEY_FAVORITES, arr.toString()).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class FavoriteItem {
        public String destination;
        public int days;
        public String date;
        public String planJson;   // 完整的后端返回JSON
        public long timestamp;    // 收藏时间
    }
}