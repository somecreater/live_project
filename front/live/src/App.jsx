import { Routes, Route } from 'react-router-dom';
import HomePage from './common/page/HomePage';
import LoginPage from './user/page/LoginPage';
import SignPage from './user/page/SignPage';
import MyPage from './user/page/MyPage';
import MySubscriptionPage from './user/page/MySubscriptionPage';
import ManagerPage from './manager/page/ManagerPage';
import UpdateUserPage from './user/page/UpdateUserPage';
import ChannelPage from './channel/page/ChannelPage';
import MyChannelPage from './channel/page/MyChannelPage';
import ChannelDetailPage from './channel/page/ChannelDetailPage';

import { BrowserRouter } from 'react-router-dom'
import AppLayout from './AppLayout';
import "./App.css"
import VideoUploadPage from './video/page/VideoUploadPage';
import VideoListPage from './video/page/VideoListPage';
import VideoDetailPage from './video/page/VideoDetailPage';


function App() {

  return (
    <>
      <BrowserRouter>
        <AppLayout>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/user/login" element={<LoginPage />} />
            <Route path="/user/sign" element={<SignPage />} />
            <Route path="/user/mypage" element={<MyPage />} />
            <Route path="/user/subscriptions" element={<MySubscriptionPage />} />
            <Route path="/user/update" element={<UpdateUserPage />} />
            <Route path="/manager" element={<ManagerPage />} />

            <Route path="/channel" element={<ChannelPage />} />
            <Route path="/channel/:id" element={<ChannelDetailPage />} />
            <Route path="/channel/my_channel" element={<MyChannelPage />} />
            <Route path="/video" element={<VideoListPage />} />
            <Route path="/video/upload" element={<VideoUploadPage />} />
            <Route path="/video/:videoId" element={<VideoDetailPage />} />

            <Route path="/manager" element={<ManagerPage />} />
          </Routes>
        </AppLayout>
      </BrowserRouter>
    </>
  )
}

export default App
