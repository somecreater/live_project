import { useEffect, useRef, useState } from "react";
import { userStateStore } from "../../common/context/userStateStore";
import ApiService from "../../common/api/ApiService";
import { Button, Form, Image } from "react-bootstrap";
import UserProfileImage from "../component/UserProfileImage";

// 백엔드(CommonService.isSafeFile)가 허용하는 이미지 형식
const ALLOWED_IMAGE_TYPES = ["image/png", "image/jpeg", "image/gif"];

function formatFileSize(bytes) {
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)}MB`;
  return `${Math.ceil(bytes / 1024)}KB`;
}

function UserProfileImageForm() {
  const { user, getUserProfile } = userStateStore();
  const [preViewUrl, setPreViewUrl] = useState("");
  const [file, setFile] = useState(null);
  const fileInputRef = useRef();

  const revokePreview = (url) => {
    if (url) {
      URL.revokeObjectURL(url);
    }
  };

  useEffect(() => {
    return () => {
      revokePreview(preViewUrl);
    };
  }, [preViewUrl]);

  const handleFilechange = (e) => {
    const selected = e.target.files?.[0];
    revokePreview(preViewUrl);
    if (!selected) {
      setPreViewUrl("");
      setFile(null);
      return;
    }
    // 허용 형식만 미리 걸러낸다. 용량 한도는 서버 설정을 따르므로 초과 시 서버 응답 메시지(허용 용량 포함)로 안내한다.
    if (!ALLOWED_IMAGE_TYPES.includes(selected.type)) {
      alert("PNG, JPG, GIF 이미지만 업로드할 수 있습니다.");
      e.target.value = "";
      setPreViewUrl("");
      setFile(null);
      return;
    }
    setFile(selected);
    const url = URL.createObjectURL(selected);
    setPreViewUrl(url);
  };

  const handleFileCancel = () => {
    revokePreview(preViewUrl);
    setFile(null);
    setPreViewUrl("");
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
  };

  const fileUpload = async (e) => {
    e.preventDefault();
    if (!user?.loginId) {
      alert("로그인 정보를 확인할 수 없습니다.");
      return;
    }
    if (file == null) {
      alert("먼저 파일을 선택하세요.");
      return;
    }
    try {
      const formData = new FormData();
      formData.append("file", file);
      const response = await ApiService.profile_image.upload(formData);
      const data = response.data;
      const sizeText = data?.image?.size != null ? ` (${data.image.size} byte)` : "";
      alert(`${user.loginId} 님이 프로필 이미지를 수정하셨습니다.${sizeText}`);
      localStorage.removeItem("profileImageUrl");
      await getUserProfile(user.loginId);
      handleFileCancel();
    } catch (error) {
      console.error(error);
      alert(error.message || "프로필 이미지 업로드에 실패했습니다.");
    }
  };

  const handleDelete = async (e) => {
    e.preventDefault();
    if (!user?.loginId) {
      alert("로그인 정보를 확인할 수 없습니다.");
      return;
    }
    try {
      const response = await ApiService.profile_image.delete();
      const data = response.data;
      if (data.result) {
        alert("회원님의 프로필 이미지가 삭제되었습니다.");
        localStorage.removeItem("profileImageUrl");
        await getUserProfile(user.loginId);
      }
    } catch (error) {
      console.error(error);
      alert(error.message || "프로필 이미지 삭제에 실패했습니다.");
    }
  };

  return (
    <Form onSubmit={fileUpload}>
      <Form.Group className="mb-3">
        <Form.Label>기존 프로필 이미지</Form.Label><br />
        <UserProfileImage />
      </Form.Group>

      {preViewUrl ? (
        <Image
          width={100}
          height={100}
          src={preViewUrl}
          style={{ objectFit: 'cover', borderRadius: '50%', backgroundColor: 'whitesmoke' }}
          rounded
          className="mb-3"
        />
      ) : (
        <div
          className="mb-3"
          style={{
            width: 160,
            height: 160,
            border: "1px dashed #ccc",
            borderRadius: "50%",
            display: "flex",
            alignItems: "center",
            justifyContent: "center"
          }}
        >
          <span>프로필 이미지</span>
        </div>
      )}
      <Form.Control type="file" accept={ALLOWED_IMAGE_TYPES.join(",")} ref={fileInputRef} onChange={handleFilechange} className="mb-1" />
      <Form.Text className="d-block text-muted mb-3">
        PNG, JPG, GIF 형식{file != null ? ` · 선택한 파일 ${formatFileSize(file.size)}` : ""}
      </Form.Text>

      <div className="d-flex gap-2 flex-wrap">
        {file != null && (
          <>
            <Button type="submit" variant="primary">프로필 이미지 등록(수정)하기</Button>
            <Button type="button" variant="outline-secondary" onClick={handleFileCancel}>선택 취소</Button>
          </>
        )}
        <Button
          type="button"
          variant="danger"
          onClick={handleDelete}
        >
          프로필 이미지 삭제
        </Button>
      </div>
    </Form>
  );
}

export default UserProfileImageForm;