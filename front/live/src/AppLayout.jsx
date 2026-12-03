import { useEffect, useState } from "react";
import Footer from "./common/component/Footer";
import SideMenu from "./common/component/SideMenu";
import TopMenu from "./common/component/TopMenu";
import AlertSystem from "./common/component/AlertSystem";

import { userStateStore } from "./common/context/userStateStore";
import { alertStateStore } from "./common/context/alertStateStore";
import { managerMessageStore } from "./common/context/managerMessageStore";
import { imageCacheStore } from "./common/context/imageCacheStore";

function AppLayout({ children }) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const { getUserInfo, getUserChannel, isAuthenticated } = userStateStore();

  useEffect(() => {
    const handleUnauthorized = () => {
      userStateStore.getState().clearUser();
      alertStateStore.getState().disconnect();
      managerMessageStore.getState().disconnect();
      imageCacheStore.getState().clearCache();
    };
    window.addEventListener("auth:unauthorized", handleUnauthorized);
    return () => window.removeEventListener("auth:unauthorized", handleUnauthorized);
  }, []);

  useEffect(() => {
    const loginId = localStorage.getItem("loginId");
    if (loginId && !isAuthenticated) {
      getUserInfo();
      getUserChannel();
    }
  }, [isAuthenticated, getUserInfo, getUserChannel]);

  return (
    <>
      <div className="app-container">
        <AlertSystem />
        <TopMenu />
        <div className="content-wrapper">
          <aside className={`sidebar ${sidebarCollapsed ? "collapsed" : ""}`}>
            <SideMenu collapsed={sidebarCollapsed} toggle={() => setSidebarCollapsed(!sidebarCollapsed)} />
          </aside>
          <main className={`main-area ${sidebarCollapsed ? "collapsed" : ""}`}>
            {children}
          </main>
        </div>
        <Footer />
      </div>
    </>
  );
}

export default AppLayout;