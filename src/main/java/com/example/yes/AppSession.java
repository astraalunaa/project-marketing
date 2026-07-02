package com.example.yes;

/**
 * Menyimpan data sesi user yang sedang login.
 * Karena aplikasi ini adalah aplikasi desktop single-user (satu instance = satu user),
 * sebuah singleton sudah cukup untuk membawa data login (user_id, store_id, dst.)
 * dari LoginController ke MasterController tanpa perlu mengubah constructor FXML.
 */
public final class AppSession {

    private static AppSession instance;

    private int userId;
    private String username;
    private String displayName;
    private int storeId;
    private String storeName;

    private AppSession() {
    }

    public static AppSession getInstance() {
        if (instance == null) {
            instance = new AppSession();
        }
        return instance;
    }

    /** Dipanggil saat logout agar sesi sebelumnya tidak "nyangkut". */
    public void clear() {
        userId = 0;
        username = null;
        displayName = null;
        storeId = 0;
        storeName = null;
    }

    public boolean isLoggedIn() {
        return storeId > 0;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getStoreId() {
        return storeId;
    }

    public void setStoreId(int storeId) {
        this.storeId = storeId;
    }

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }
}
