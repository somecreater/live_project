import { useEffect, useState } from "react";
import { userStateStore } from "../../common/context/userStateStore";
import { Form,Button,InputGroup } from "react-bootstrap";
import ApiService from "../../common/api/ApiService";
import { useNavigate } from "react-router-dom";

function UpdateForm(){
  const navigate= useNavigate();
  const {getUserInfo, user, isAuthenticated}=userStateStore();
  const [mailSend, setMailSend] = useState(false);
  const [code, setCode] = useState("");
  const [verifiedEmail, setVerifiedEmail] = useState("");
  const [updateUser,setUpdateUser]=useState({
    loginId: "",
    email: "",
    password: "",
    phone: "",
    nickname: "",
    loginType: "",
    userType: "",
    createdAt: "",
    updateAt: ""
  });

  useEffect(() => {
    if (user) {
      setUpdateUser({
        loginId: user.loginId,
        email: user.email,
        password: "",
        phone: user.phone,
        nickname: user.nickname,
        loginType: user.loginType,
        userType: user.userType,
        createdAt: user.createdAt,
        updatedAt: user.updatedAt
      });
    }
  }, [user]);

  const handleChange= (e)=>{
    const { name, value } = e.target;
    if (name === "email") {
      setMailSend(false);
      setCode("");
      setVerifiedEmail("");
    }
    setUpdateUser((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  const handleEmailVerification = async () => {
    try {
      const response = await ApiService.mail.send_verification({ email: updateUser.email });
      if (response.data.result) {
        setMailSend(true);
        alert(`${updateUser.email} 으로 인증코드를 전송했습니다.`);
      } else {
        alert("인증코드를 전송하지 못했습니다. 이메일 주소와 전송 제한을 확인해주세요.");
      }
    } catch (error) {
      console.error(error);
      alert("인증코드 전송 중 오류가 발생했습니다.");
    }
  };

  const handleEmailCheck = async () => {
    try {
      const response = await ApiService.mail.check_verification({
        email: updateUser.email,
        token: code
      });
      if (response.data.result) {
        setVerifiedEmail(updateUser.email);
        setMailSend(false);
        setCode("");
        alert("이메일 인증이 완료되었습니다.");
      } else {
        alert("인증코드가 올바르지 않거나 만료되었습니다.");
      }
    } catch (error) {
      console.error(error);
      alert("이메일 인증 확인 중 오류가 발생했습니다.");
    }
  };

  const handleUpdate= async (e)=>{
    e.preventDefault();
    if (updateUser.email !== user.email && verifiedEmail !== updateUser.email) {
      alert("이메일을 변경하려면 새 이메일 인증을 완료해주세요.");
      return;
    }
    try{
      const response= await ApiService.user.update({
        loginId: user.loginId,
        email: updateUser.email,
        password: updateUser.password,
        phone: updateUser.phone,
        nickname: updateUser.nickname,
        loginType: user.loginType,
        userType: updateUser.userType,
        createdAt: user.createdAt,
        updateAt: user.updatedAt
      });

      const data= response.data;
      const newUser = data.newUser;
      if(data.result){
         alert(newUser.loginId+"님, 정상적으로 회원 정보가 변경되었습니다.");
         getUserInfo();
         navigate('/user/mypage');
      }
    }catch(error){
      console.log(error);
    }
  };

  if (!user || !isAuthenticated) return <p>Loading...</p>;

  return (
    <Form 
      onSubmit={handleUpdate}
      className="p-4 border rounded shadow-sm" 
      style={{ maxWidth: "400px", margin: "0 auto" }}
    >
      <Form.Group  className="mb-3">
        <Form.Label className="form-label">email</Form.Label>
        {user.loginType == 'NORMAL' ?
        (
          <Form.Control
            type="text"
            name="email"
            placeholder="email"
            value={updateUser.email}
            onChange={handleChange}
          />
        ):(
          <Form.Control plaintext readOnly defaultValue={user.email} />
        )}
      </Form.Group>

      {user.loginType === "NORMAL" && updateUser.email !== user.email && (
        <Form.Group className="mb-3">
          {verifiedEmail === updateUser.email ? (
            <p className="text-muted mt-3 text-center">✓ 이메일 인증 완료</p>
          ) : mailSend ? (
            <>
              <InputGroup className="mb-3">
                <InputGroup.Text>CODE</InputGroup.Text>
                <Form.Control
                  type="text"
                  placeholder="EMAIL CODE"
                  value={code}
                  onChange={(event) => setCode(event.target.value)}
                />
              </InputGroup>
              <Button type="button" className="w-100" onClick={handleEmailCheck}>
                인증코드 확인
              </Button>
            </>
          ) : (
            <Button type="button" className="w-100" onClick={handleEmailVerification}>
              인증코드 전송
            </Button>
          )}
        </Form.Group>
      )}

      <Form.Group  className="mb-3">
        <Form.Label className="form-label">phone</Form.Label>
        <Form.Control 
          className="form-control" 
          type="text" 
          name="phone" 
          placeholder="phone" 
          value={updateUser.phone} 
          onChange={handleChange}
        />
      </Form.Group>

      <Form.Group  className="mb-3">
        <Form.Label className="form-label">NickName</Form.Label>
        <Form.Control 
          className="form-control" 
          type="text" 
          name="nickname" 
          placeholder="nickname" 
          value={updateUser.nickname} 
          onChange={handleChange}
        />
      </Form.Group>

      <Button variant="primary" type="submit">회원정보 수정</Button>

    </Form>
  );
}

export default UpdateForm;