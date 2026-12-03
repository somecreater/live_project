import { Button } from "react-bootstrap";
import ApiService from "../../common/api/ApiService";
import { useNavigate } from "react-router-dom";
import { alertStateStore } from "../../common/context/alertStateStore";
import { managerMessageStore } from "../../common/context/managerMessageStore";
import { imageCacheStore } from "../../common/context/imageCacheStore";
import { userStateStore } from "../../common/context/userStateStore";

function LogoutButton() {
  const navigate = useNavigate();
  const clearUser = userStateStore((state) => state.clearUser);
  const logout = async () => {
    try {
      await ApiService.user.logout();
      clearUser();
      alertStateStore.getState().disconnect();
      managerMessageStore.getState().disconnect();
      imageCacheStore.getState().clearCache();
      navigate('/user/login');
    } catch (error) {
      alert("로그아웃 실패!!");
      console.error(error);
    }
  };

  return (
    <Button
      type="button"
      variant="danger"
      onClick={logout}
    >
      로그아웃
    </Button>
  );
}

export default LogoutButton;