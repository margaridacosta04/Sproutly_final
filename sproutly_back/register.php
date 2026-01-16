<?php
header("Content-Type: application/json; charset=utf-8");
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  $data = json_decode(file_get_contents("php://input"), true);

  $name = trim($data["name"] ?? "");
  $email = trim($data["email"] ?? "");
  $password = trim($data["password"] ?? "");

  if ($name === "" || $email === "" || $password === "") {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"Campos em falta"]);
    exit;
  }

  // Email já existe?
  $chk = $conn->prepare("SELECT id FROM users WHERE email=? LIMIT 1");
  $chk->bind_param("s", $email);
  $chk->execute();
  $exists = $chk->get_result()->fetch_assoc();
  $chk->close();

  if ($exists) {
    echo json_encode(["status"=>"error","message"=>"Email já registado"]);
    exit;
  }

  // Por defeito USER
  $role = "USER";

  $stmt = $conn->prepare("INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)");
  $stmt->bind_param("ssss", $name, $email, $password, $role);
  $stmt->execute();
  $stmt->close();

  echo json_encode(["status"=>"success","message"=>"Conta criada com sucesso"]);

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status"=>"error","message"=>$e->getMessage()]);
}
