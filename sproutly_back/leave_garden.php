<?php
error_reporting(0);
header('Content-Type: application/json');

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) {
  echo json_encode(["status"=>"error","message"=>"DB connection failed"]);
  exit;
}

$data = json_decode(file_get_contents('php://input'), true);

$gardenId = isset($data["garden_id"]) ? intval($data["garden_id"]) : 0;
$userId = isset($data["user_id"]) ? intval($data["user_id"]) : 0;
$reason = isset($data["reason"]) ? $data["reason"] : "";

if ($gardenId<=0 || $userId<=0 || trim($reason)=="") {
  echo json_encode(["status"=>"error","message"=>"Dados em falta (motivo obrigatório)"]);
  $conn->close(); exit;
}

// remover membro
$stmt = $conn->prepare("DELETE FROM garden_members WHERE garden_id=? AND user_id=?");
$stmt->bind_param("ii", $gardenId, $userId);
$stmt->execute();
$stmt->close();

// owner
$stmtG = $conn->prepare("SELECT ownerEmail, name FROM gardens WHERE id=?");
$stmtG->bind_param("i", $gardenId);
$stmtG->execute();
$resG = $stmtG->get_result();
$g = $resG->fetch_assoc();
$stmtG->close();

if ($g) {
  $ownerEmail = $g["ownerEmail"];
  $gardenName = $g["name"];

  $stmtO = $conn->prepare("SELECT id FROM users WHERE email=?");
  $stmtO->bind_param("s", $ownerEmail);
  $stmtO->execute();
  $resO = $stmtO->get_result();
  $o = $resO->fetch_assoc();
  $stmtO->close();

  if ($o) {
    $ownerId = intval($o["id"]);
    $title = "Membro saiu da horta";
    $msg = "Um membro saiu de '$gardenName'. Motivo: $reason";
    $type = "INFO";

    $stmtN = $conn->prepare("INSERT INTO notifications (user_id, title, message, type, related_garden_id) VALUES (?,?,?,?,?)");
    $stmtN->bind_param("isssi", $ownerId, $title, $msg, $type, $gardenId);
    $stmtN->execute();
    $stmtN->close();
  }
}

echo json_encode(["status"=>"success","message"=>"Saíste da horta"]);

$conn->close();
?>
