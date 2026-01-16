<?php
error_reporting(0);
ini_set('display_errors', 0);
header('Content-Type: application/json; charset=utf-8');

function out($arr){ echo json_encode($arr, JSON_UNESCAPED_UNICODE); exit; }

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) out(["status"=>"error","message"=>"DB connection failed"]);
$conn->set_charset("utf8mb4");

$data = json_decode(file_get_contents("php://input"), true);

$gardenId = intval($data["gardenId"] ?? 0);
$action = strtoupper(trim($data["action"] ?? ""));
$reviewerUserId = intval($data["reviewerUserId"] ?? 0);
$reason = trim($data["reason"] ?? "");

if ($gardenId<=0 || $reviewerUserId<=0 || !in_array($action, ["APPROVE","REJECT"])) {
  out(["status"=>"error","message"=>"Invalid payload"]);
}

$u = $conn->prepare("SELECT role FROM users WHERE id=? LIMIT 1");
$u->bind_param("i", $reviewerUserId);
$u->execute();
$ur = $u->get_result()->fetch_assoc();
$u->close();

if (!$ur || strtoupper(trim($ur["role"] ?? "")) !== "ADMIN") {
  out(["status"=>"error","message"=>"Not authorized"]);
}

if ($action === "APPROVE") {
  $stmt = $conn->prepare("
    UPDATE gardens
    SET status='ACTIVE', reviewed_by_user_id=?, reviewed_at=NOW(), rejection_reason=NULL
    WHERE id=? AND status='PENDING'
  ");
  $stmt->bind_param("ii", $reviewerUserId, $gardenId);
  $stmt->execute();
  $stmt->close();

  out(["status"=>"success","message"=>"Horta aprovada"]);
}

if ($reason === "") {
  out(["status"=>"error","message"=>"Motivo obrigatório para recusar"]);
}

$stmt = $conn->prepare("
  UPDATE gardens
  SET status='REJECTED', reviewed_by_user_id=?, reviewed_at=NOW(), rejection_reason=?
  WHERE id=? AND status='PENDING'
");
$stmt->bind_param("isi", $reviewerUserId, $reason, $gardenId);
$stmt->execute();
$stmt->close();

out(["status"=>"success","message"=>"Horta recusada"]);
