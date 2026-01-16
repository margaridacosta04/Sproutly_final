<?php
error_reporting(E_ALL);
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);
header('Content-Type: application/json; charset=utf-8');

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  $name = $_POST["name"] ?? null;
  $location = $_POST["location"] ?? "";
  $description = $_POST["description"] ?? "";
  $motivation = $_POST["motivation"] ?? null;
  $managerId = intval($_POST["manager_user_id"] ?? 0);

  if (!$name || !$motivation || $managerId <= 0) {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"Campos em falta: name, motivation, manager_user_id"]);
    exit;
  }

  // upload opcional (campo "photo")
  $photoUrl = null;
  if (isset($_FILES["photo"]) && $_FILES["photo"]["error"] === UPLOAD_ERR_OK) {
    $uploadDir = __DIR__ . "/uploads/gardens";
    if (!is_dir($uploadDir)) mkdir($uploadDir, 0777, true);

    $ext = pathinfo($_FILES["photo"]["name"], PATHINFO_EXTENSION);
    $filename = "garden_" . time() . "_" . mt_rand(1000,9999) . ($ext ? ".".$ext : "");
    $dest = $uploadDir . "/" . $filename;

    if (!move_uploaded_file($_FILES["photo"]["tmp_name"], $dest)) {
      throw new Exception("Falha ao guardar imagem.");
    }

    $photoUrl = "uploads/gardens/" . $filename;
  }

  $status = "PENDING";

  $stmt = $conn->prepare("
    INSERT INTO gardens (name, location, description, motivation, photo_url, status, manager_user_id, created_by_user_id)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
  ");
  $stmt->bind_param("ssssssii",
    $name, $location, $description, $motivation, $photoUrl, $status, $managerId, $managerId
  );
  $stmt->execute();

  $gardenId = $conn->insert_id;

  // auto-membro do criador
  $stmt2 = $conn->prepare("INSERT IGNORE INTO garden_members (garden_id, user_id) VALUES (?, ?)");
  $stmt2->bind_param("ii", $gardenId, $managerId);
  $stmt2->execute();

  // --------- NOTIFICAÇÃO PARA ADMIN (type ENUM: INFO/ACTION) ----------
  $adminId = 0;
  $adm = $conn->query("SELECT id FROM users WHERE UPPER(TRIM(role))='ADMIN' ORDER BY id ASC LIMIT 1");
  if ($adm && $adm->num_rows > 0) {
    $adminId = intval($adm->fetch_assoc()["id"]);
  }

  if ($adminId > 0) {
    $title = "Horta pendente";
    $msg   = "Nova horta para aprovação: " . $name;
    $type  = "ACTION"; // ✅ porque enum só aceita INFO/ACTION

    $stmtN = $conn->prepare("
      INSERT INTO notifications (user_id, title, message, type, related_garden_id, created_at)
      VALUES (?, ?, ?, ?, ?, NOW())
    ");
    $stmtN->bind_param("isssi", $adminId, $title, $msg, $type, $gardenId);
    $stmtN->execute();
  }
  // -------------------------------------------------------------------

  echo json_encode([
    "status" => "success",
    "message" => "Horta criada (PENDING).",
    "gardenId" => $gardenId
  ]);

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status"=>"error","message"=>$e->getMessage()]);
}
