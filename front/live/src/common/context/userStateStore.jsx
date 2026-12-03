import { create } from "zustand";
import ApiService from "../api/ApiService";

const AUTH_STORAGE_KEYS = ["loginId", "channelName", "profileImageUrl", "profileImageUserId"];

export function clearAuthStorage() {
  AUTH_STORAGE_KEYS.forEach((key) => localStorage.removeItem(key));
}

export const userStateStore = create((set, get) => ({
  user: null,
  channel: null,
  isAuthenticated: false,
  defaultProfileImageUrl: '/image/default_user_profile_image.png',
  profileImageUrl: null,

  setUser: (user) => set({ user, isAuthenticated: true }),
  clearUser: () => {
    clearAuthStorage();
    set({
      user: null,
      channel: null,
      isAuthenticated: false,
      profileImageUrl: null,
    });
  },

  getUserInfo: async () => {
    try {
      const response = await ApiService.user.info();
      const data = response.data;

      if (data?.result && data.user_info) {
        set({ user: data.user_info, isAuthenticated: true });
        localStorage.setItem("loginId", data.user_info.loginId);
        return data.user_info;
      }
      get().clearUser();
      return null;
    } catch (error) {
      console.error("사용자 정보 조회 실패:", error);
      get().clearUser();
      return null;
    }
  },

  getUserChannel: async () => {
    try {
      const response = await ApiService.channel.my_channel();
      const data = response.data;

      if (data?.result && data.my_channel) {
        set({ channel: data.my_channel });
        localStorage.setItem("channelName", data.my_channel.name);
        return data.my_channel;
      }
      localStorage.removeItem("channelName");
      set({ channel: null });
      return null;
    } catch (error) {
      console.error("내 채널 조회 실패:", error);
      localStorage.removeItem("channelName");
      set({ channel: null });
      return null;
    }
  },

  getUserProfile: async (userId, forceRefresh = false) => {
    if (!userId) {
      set({ profileImageUrl: null });
      return null;
    }
    try {
      const orgUrl = localStorage.getItem("profileImageUrl");
      const cachedUserId = localStorage.getItem("profileImageUserId");
      if (!forceRefresh && orgUrl && cachedUserId === userId) {
        set({ profileImageUrl: orgUrl });
        return orgUrl;
      }

      const response = await ApiService.profile_image.read_image(userId);
      const imageUrl = response.data?.image_url || null;

      if (imageUrl) {
        set({ profileImageUrl: imageUrl });
        localStorage.setItem("profileImageUrl", imageUrl);
        localStorage.setItem("profileImageUserId", userId);
      } else {
        set({ profileImageUrl: null });
        localStorage.removeItem("profileImageUrl");
        localStorage.removeItem("profileImageUserId");
      }
      return imageUrl;
    } catch (error) {
      set({ profileImageUrl: null });
      console.error(error);
      localStorage.removeItem("profileImageUrl");
      localStorage.removeItem("profileImageUserId");
      return null;
    }
  },

  getUserProfileCache: (expectedUserId) => {
    const orgUrl = localStorage.getItem("profileImageUrl");
    const cachedUserId = localStorage.getItem("profileImageUserId");
    if (orgUrl && (!expectedUserId || cachedUserId === expectedUserId)) {
      set({ profileImageUrl: orgUrl });
    }
  },

  clearProfileImage: () => {
    localStorage.removeItem("profileImageUrl");
    localStorage.removeItem("profileImageUserId");
    set({ profileImageUrl: null });
  }
}));