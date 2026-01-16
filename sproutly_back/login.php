<?php
error_reporting(0);
header('Content-Type: application/json');

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) {
  echo json_encode(["status" => "error", "message" => "Erro BD"]);
  exit();
}

$data = json_decode(file_get_contents('php://input'), true);

$email = isset($data["email"]) ? trim($data["email"]) : "";
$pass  = isset($data["password"]) ? trim($data["password"]) : "";

if ($email === "" || $pass === "") {
  echo json_encode(["status" => "error", "message" => "Dados em falta"]);
  $conn->close();
  exit();
}

/*
  IMPORTANTE:
  - Seleciona explicitamente role para não haver confusões com SELECT *
  - Usa prepared statement para evitar SQL injection
*/
$stmt = $conn->prepare("SELECT id, name, email, role FROM users WHERE email=? AND password=? LIMIT 1");
$stmt->bind_param("ss", $email, $pass);
$stmt->execute();
$res = $stmt->get_result();
$user = $res->fetch_assoc();
$stmt->close();

if (!$user) {
  echo json_encode(["status" => "error", "message" => "Dados incorretos"]);
  $conn->close();
  exit();
}

// Normalizações para o Android (e para evitar 'ADMIN ' ou 'admin')
$user["id"] = intval($user["id"]);
$user["name"] = isset($user["name"]) ? $user["name"] : "";
$user["email"] = isset($user["email"]) ? $user["email"] : "";
$user["role"] = strtoupper(trim($user["role"]));

// Debug opcional (se quiseres confirmar no Postman/Android):
// $user["_debug_role_raw"] = $user["role"];

echo json_encode([
  "status" => "success",
  "user" => $user
]);

$conn->close();
?>
