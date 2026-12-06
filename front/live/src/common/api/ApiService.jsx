import RefreshApi from "./RefreshApi";
import { API_END_POINT } from "./Api";

/**
 * API 호출 서비스.
 */
const ApiService = {
  manager: {
    send_manager_message: (dto) => RefreshApi.post(API_END_POINT.manager.send_manager_message, dto),
    get_user_list: (dto) => RefreshApi.post(API_END_POINT.manager.get_user_list, dto),
    get_channel_list: (dto) => RefreshApi.post(API_END_POINT.manager.get_channel_list, dto),
    get_message_list: (dto) => RefreshApi.post(API_END_POINT.manager.get_message_list, dto),
    get_video_list: (dto) => RefreshApi.post(API_END_POINT.manager.get_video_list, dto),
    get_post_list: (dto) => RefreshApi.post(API_END_POINT.manager.get_post_list, dto),
    force_user_delete: (id) => RefreshApi.post(`${API_END_POINT.manager.force_user_delete}/${encodeURIComponent(id)}`, null, { timeout: 60000 }),
    force_channel_delete: (id) => RefreshApi.post(`${API_END_POINT.manager.force_channel_delete}/${encodeURIComponent(id)}`, null, { timeout: 60000 }),
    force_message_delete: (dto) => RefreshApi.post(API_END_POINT.manager.force_message_delete, dto),
    force_video_delete: (dto) => RefreshApi.post(API_END_POINT.manager.force_video_delete, dto),
    force_post_delete: (id) => RefreshApi.post(`${API_END_POINT.manager.force_post_delete}/${encodeURIComponent(id)}`),
  },
  manager_message: {
    get_list: (dto) => RefreshApi.post(API_END_POINT.manager_message.get_list, dto),
    read_message: (id) => RefreshApi.post(`${API_END_POINT.manager_message.read_message}/${encodeURIComponent(id)}`),
    read_message_all: () => RefreshApi.post(API_END_POINT.manager_message.read_message_all),
    delete_message: (id) => RefreshApi.post(`${API_END_POINT.manager_message.delete_message}/${encodeURIComponent(id)}`),
    delete_message_all: () => RefreshApi.post(API_END_POINT.manager_message.delete_message_all)
  },
  alert: {
    get_list: (dto) => RefreshApi.post(API_END_POINT.alert.get_list, dto),
    get_read: (id) => RefreshApi.post(`${API_END_POINT.alert.read_alert}/${encodeURIComponent(id)}`),
    get_read_all: () => RefreshApi.post(API_END_POINT.alert.read_alert_all),
    get_delete: (id) => RefreshApi.post(`${API_END_POINT.alert.delete_alert}/${encodeURIComponent(id)}`),
    get_delete_all: () => RefreshApi.post(API_END_POINT.alert.delete_alert_all)
  },
  user: {
    login: (dto) => RefreshApi.post(API_END_POINT.user.login, dto),
    logout: () => RefreshApi.post(API_END_POINT.user.logout),
    register: (dto) => RefreshApi.post(API_END_POINT.user.register, dto),
    info: () => RefreshApi.get(API_END_POINT.user.info),
    update: (dto) => RefreshApi.post(API_END_POINT.user.update, dto),
    reset_password: (dto) => RefreshApi.post(API_END_POINT.user.reset_password, dto),
    delete: (dto) => RefreshApi.post(API_END_POINT.user.delete, dto)
  },

  mail: {
    send_verification: (dto) => RefreshApi.post(API_END_POINT.mail.sendVerification, dto),
    check_verification: (dto) => RefreshApi.post(API_END_POINT.mail.checkVerification, dto),
    send_mail_login_id: (dto) => RefreshApi.post(API_END_POINT.mail.sendMailLoginId, dto),
    search_login_id: (dto) => RefreshApi.post(API_END_POINT.mail.getLoginId, dto),
    send_mail_password: (dto) => RefreshApi.post(API_END_POINT.mail.sendMailPass, dto),
    search_password: (dto) => RefreshApi.post(API_END_POINT.mail.getPass, dto)
  },

  profile_image: {
    upload: (formData) => RefreshApi.post(API_END_POINT.user_profile_image.upload, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    }),
    delete: () => RefreshApi.post(API_END_POINT.user_profile_image.delete),
    get_info: (userId) => RefreshApi.get(API_END_POINT.user_profile_image.get_info, {
      params: { user_id: userId }
    }),
    download: (userId) => RefreshApi.get(API_END_POINT.user_profile_image.download, {
      params: { user_id: userId },
      responseType: 'blob'
    }),
    read_image: (userId) => RefreshApi.get(API_END_POINT.user_profile_image.read_image, {
      params: { user_id: userId }
    })
  },

  channel: {
    create: (dto) => RefreshApi.post(API_END_POINT.channel.create, dto),
    update: (dto) => RefreshApi.post(API_END_POINT.channel.update, dto),
    delete: (dto) => RefreshApi.post(API_END_POINT.channel.delete, dto),
    info: (id) => RefreshApi.get(`${API_END_POINT.channel.info}/${encodeURIComponent(id)}`),
    my_channel: () => RefreshApi.get(API_END_POINT.channel.my_channel),
    search: (dto) => RefreshApi.post(API_END_POINT.channel.search, dto)
  },

  subscription: {
    is_subscribed: (channel_name) => RefreshApi.get(API_END_POINT.subscription.is_subscribed, {
      params: { channel_name }
    }),
    user_list: (dto) => RefreshApi.post(API_END_POINT.subscription.user_list, dto),
    my_subscription: (dto) => RefreshApi.post(API_END_POINT.subscription.my_subscription, dto),
    channel_list: (dto) => RefreshApi.post(API_END_POINT.subscription.channel_list, dto),
    my_channel: (dto) => RefreshApi.post(API_END_POINT.subscription.my_channel, dto),
    insert: (dto) => RefreshApi.post(API_END_POINT.subscription.insert, dto),
    update: (dto) => RefreshApi.post(API_END_POINT.subscription.update, dto),
    delete: (dto) => RefreshApi.post(API_END_POINT.subscription.delete, dto)
  },

  cover: {
    upload: (formData) => RefreshApi.post(API_END_POINT.cover.upload, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    }),
    delete: () => RefreshApi.post(API_END_POINT.cover.delete),
    get_info: (channelName) => RefreshApi.get(API_END_POINT.cover.get_info, {
      params: { channel_name: channelName }
    }),
    download: (channelName) => RefreshApi.get(API_END_POINT.cover.download, {
      params: { channel_name: channelName },
      responseType: 'blob'
    }),
    read_image: (channelName) => RefreshApi.get(API_END_POINT.cover.read_image, {
      params: { channel_name: channelName }
    })
  },

  post: {
    read: (id) => RefreshApi.get(`${API_END_POINT.post.read}/${encodeURIComponent(id)}`),
    list: (dto) => RefreshApi.post(API_END_POINT.post.list, dto),
    write: (dto) => RefreshApi.post(API_END_POINT.post.write, dto),
    update: (dto) => RefreshApi.post(API_END_POINT.post.update, dto),
    delete: (dto) => RefreshApi.post(API_END_POINT.post.delete, dto)
  },
  video_old: {// 해당 메소드는 사용 안함(내부 주석처리)
    upload_url: (dto) => RefreshApi.post(API_END_POINT.video.upload_url, dto),
    multipart_upload_url_request: (dto) => RefreshApi.post(API_END_POINT.video.multipart_upload_url_request, dto),
    multipart_upload_url: (dto) => RefreshApi.post(API_END_POINT.video.multipart_upload_url, dto),
    multipart_upload_complete: (dto) => RefreshApi.post(API_END_POINT.video.multipart_upload_complete, dto),
    multipart_upload_abort: (dto) => RefreshApi.post(API_END_POINT.video.multipart_upload_abort, dto),
    upload_validate: (id) => RefreshApi.post(`${API_END_POINT.video.upload_validate}?video_id=${id}`),
    get_video: (id) => RefreshApi.get(`${API_END_POINT.video.get_video}/${id}/hls/master.m3u8`),
    get_video_playlist: (id, key) => RefreshApi.get(`${API_END_POINT.video.get_video_playlist}/${id}/hls/playlist`, {
      params: { key }
    }),
    list: (dto) => RefreshApi.post(API_END_POINT.video.list, dto),
    delete: (dto) => RefreshApi.post(API_END_POINT.video.delete, dto)
  },
  video: {
    createSingleUpload: (dto, context) => RefreshApi.post(
      API_END_POINT.video_refactoring.singleUpload, dto,
      { params: { channelName: context.channelName, userLoginId: context.userLoginId } }
    ),
    createMultipartUpload: (dto, context) => RefreshApi.post(
      API_END_POINT.video_refactoring.multipartCreate, dto,
      { params: { channelName: context.channelName, userLoginId: context.userLoginId } }
    ),
    createMultipartPartUrls: (dto, context) => RefreshApi.post(
      API_END_POINT.video_refactoring.multipartParts, dto,
      { params: { userLoginId: context.userLoginId } }
    ),
    completeMultipartUpload: (dto, context) => RefreshApi.post(
      API_END_POINT.video_refactoring.multipartComplete, dto,
      { params: { userLoginId: context.userLoginId }, timeout: 60000 }
    ),
    abortMultipartUpload: (dto, context) => RefreshApi.post(
      API_END_POINT.video_refactoring.multipartAbort, dto,
      { params: { userLoginId: context.userLoginId } }
    ),
    validateUploadedVideo: (videoId, context) => RefreshApi.post(
      `${API_END_POINT.video_refactoring.uploadValidation}/${encodeURIComponent(videoId)}/validate`, null,
      { params: { channelName: context.channelName, userLoginId: context.userLoginId }, timeout: 60000 }
    ),
    getPlayback: (videoId, context = {}) => RefreshApi.get(
      `${API_END_POINT.video_refactoring.playback}/${encodeURIComponent(videoId)}/playback`,
      { params: context.userLoginId ? { userLoginId: context.userLoginId } : {} }
    ),
    // 조회 기능(2026-11-29)
    // query: { channelName?, keyword?, page, size, sort }
    getVideoList: (query = {}) => RefreshApi.get(
      API_END_POINT.video_refactoring.list,
      { params: query }
    ),
    // query: { keyword?, page, size, sort }, context: { channelName, userLoginId }
    getChannelVideoList: (query = {}, context) => RefreshApi.get(
      API_END_POINT.video_refactoring.channelList,
      { params: { ...query, channelName: context.channelName, userLoginId: context.userLoginId } }
    ),
    getVideoDetail: (videoId, context) => RefreshApi.get(
      `${API_END_POINT.video_refactoring.detail}/${encodeURIComponent(videoId)}`,
      { params: { userLoginId: context.userLoginId } }
    ),
    // 수정·삭제 기능(2026-12-05), 채널 소유자만 가능
    // dto: { title, description, visibility, allowComments }
    updateVideo: (videoId, dto, context) => RefreshApi.patch(
      `${API_END_POINT.video_refactoring.update}/${encodeURIComponent(videoId)}`, dto,
      { params: { userLoginId: context.userLoginId } }
    ),
    deleteVideo: (videoId, context) => RefreshApi.delete(
      `${API_END_POINT.video_refactoring.remove}/${encodeURIComponent(videoId)}`,
      { params: { userLoginId: context.userLoginId }, timeout: 60000 }
    )
  }
};

export default ApiService;