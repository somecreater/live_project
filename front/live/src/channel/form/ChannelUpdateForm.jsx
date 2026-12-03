import { Button, Form } from "react-bootstrap";
import { userStateStore } from "../../common/context/userStateStore";
import { useEffect, useState } from "react";
import ApiService from "../../common/api/ApiService";

function ChannelUpdateForm() {
  const { channel, getUserChannel } = userStateStore();
  const [updateChannel, setUpdateChannel] = useState({
    id: channel?.id ?? null,
    name: channel?.name ?? "",
    description: channel?.description ?? "",
    createdAt: channel?.createdAt ?? null,
    updatedAt: channel?.updatedAt ?? null,
    user_login_id: channel?.user_login_id ?? ""
  });

  useEffect(() => {
    getUserChannel();
  }, [getUserChannel]);

  useEffect(() => {
    if (channel) {
      setUpdateChannel({
        id: channel.id,
        name: channel.name || "",
        description: channel.description || "",
        createdAt: channel.createdAt,
        updatedAt: channel.updatedAt,
        user_login_id: channel.user_login_id || ""
      });
    }
  }, [channel]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setUpdateChannel((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!updateChannel.id) {
      alert("채널 정보를 불러오는 중입니다.");
      return;
    }
    try {
      const response = await ApiService.channel.update(updateChannel);
      const data = response.data;
      if (data.result) {
        alert("채널이 수정되었습니다.");
        await getUserChannel();
      } else {
        alert("채널이 수정되지 않았습니다.");
      }
    } catch (error) {
      console.error("채널 수정 실패:", error);
      alert(error.message || "채널 수정 중 오류가 발생했습니다.");
    }
  };

  if (!channel) {
    return <p className="text-muted mb-0">채널 정보를 불러오는 중입니다...</p>;
  }

  return (
    <Form onSubmit={handleSubmit}>
      <Form.Group className="mb-3" controlId="channelUpdateName">
        <Form.Label>채널 이름</Form.Label>
        <Form.Control
          type="text"
          name="name"
          value={updateChannel.name}
          onChange={handleChange}
          required
        />
      </Form.Group>
      <Form.Group className="mb-3" controlId="channelUpdateDescription">
        <Form.Label>채널 설명</Form.Label>
        <Form.Control
          as="textarea"
          rows={3}
          name="description"
          value={updateChannel.description}
          onChange={handleChange}
        />
      </Form.Group>
      <Form.Group className="mb-3" controlId="channelUpdateOwner">
        <Form.Label>소유주 로그인 ID</Form.Label>
        <Form.Control
          type="text"
          value={updateChannel.user_login_id}
          readOnly
          plaintext
        />
      </Form.Group>
      <Button type="submit">수정</Button>
    </Form>
  );
}

export default ChannelUpdateForm;