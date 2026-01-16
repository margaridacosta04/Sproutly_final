<?php
error_reporting(0);
header('Content-Type: application/json');

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) {
  echo json_encode(["status"=>"error","message"=>"DB connection failed"]);
  exit;
}

$id = isset($_GET["id"]) ? intval($_GET["id"]) : 0;
if ($id <= 0) {
  echo json_encode(["status"=>"error","message"=>"ID em falta"]);
  $conn->close(); exit;
}

$stmt = $conn->prepare("SELECT id, garden_id, requester_user_id, requester_name, requester_age, objective, phone, email, status, decision_reason, created_at
                        FROM join_requests WHERE id=?");
$stmt->bind_param("i", $id);
$stmt->execute();
$res = $stmt->get_result();
$row = $res->fetch_assoc();
$stmt->close();

if (!$row) {
  echo json_encode(["status"=>"error","message"=>"Pedido não encontrado"]);
  $conn->close(); exit;
}

echo json_encode(["status"=>"success","request"=>$row]);
$conn->close();
?>
