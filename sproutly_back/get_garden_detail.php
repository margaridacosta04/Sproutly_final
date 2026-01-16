<?php
error_reporting(0);
header('Content-Type: application/json; charset=utf-8');

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) {
  echo json_encode(["status"=>"error","message"=>"DB connection failed"]);
  exit;
}
$conn->set_charset("utf8mb4");

$gardenId = intval($_GET["gardenId"] ?? 0);
$viewerId = intval($_GET["viewerUserId"] ?? 0);

if ($gardenId <= 0) {
  echo json_encode(["status"=>"error","message"=>"gardenId required"]);
  exit;
}

// garden
$g = null;
$stmt = $conn->prepare("
  SELECT id, name, location, description, motivation, photo_url AS photoUrl, status, manager_user_id AS managerUserId
  FROM gardens
  WHERE id=?
  LIMIT 1
");
$stmt->bind_param("i", $gardenId);
$stmt->execute();
$res = $stmt->get_result();
if ($res && $res->num_rows > 0) {
  $g = $res->fetch_assoc();
} else {
  echo json_encode(["status"=>"error","message"=>"Garden not found"]);
  exit;
}

// members
$members = [];
$ms = $conn->prepare("
  SELECT u.id AS userId, u.name, u.email
  FROM garden_members gm
  JOIN users u ON u.id = gm.user_id
  WHERE gm.garden_id=?
  ORDER BY gm.joined_at ASC
");
$ms->bind_param("i", $gardenId);
$ms->execute();
$mr = $ms->get_result();
while ($row = $mr->fetch_assoc()) {
  $members[] = $row;
}

// isMember
$isMember = false;
if ($viewerId > 0) {
  $chk = $conn->prepare("SELECT 1 FROM garden_members WHERE garden_id=? AND user_id=? LIMIT 1");
  $chk->bind_param("ii", $gardenId, $viewerId);
  $chk->execute();
  $chk->store_result();
  $isMember = ($chk->num_rows > 0);
}

echo json_encode([
  "status" => "success",
  "garden" => $g,
  "members" => $members,
  "isMember" => $isMember
], JSON_UNESCAPED_UNICODE);
