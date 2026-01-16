<?php
header("Content-Type: application/json; charset=UTF-8");
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  // multipart/form-data
  $gardenId  = intval($_POST["gardenId"] ?? 0);
  $managerId = intval($_POST["manager_user_id"] ?? 0);

  $name = trim($_POST["name"] ?? "");
  $location = trim($_POST["location"] ?? "");
  $description = trim($_POST["description"] ?? "");
  $motivation = trim($_POST["motivation"] ?? "");

  if ($gardenId<=0 || $managerId<=0 || $name==="") {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"Parâmetros inválidos"]);
    exit();
  }

  // verificar manager
  $stmt = $conn->prepare("SELECT manager_user_id FROM gardens WHERE id=? LIMIT 1");
  $stmt->bind_param("i", $gardenId);
  $stmt->execute();
  $g = $stmt->get_result()->fetch_assoc();
  $stmt->close();

  if (!$g) { http_response_code(404); echo json_encode(["status"=>"error","message"=>"Horta não encontrada"]); exit(); }
  if (intval($g["manager_user_id"]) !== $managerId) { http_response_code(403); echo json_encode(["status"=>"error","message"=>"Sem permissões"]); exit(); }

  // foto opcional
  $photoPath = null;
  if (isset($_FILES["photo"]) && $_FILES["photo"]["error"] === UPLOAD_ERR_OK) {
    $dir = __DIR__ . "/uploads/gardens/";
    if (!is_dir($dir)) mkdir($dir, 0777, true);

    $ext = pathinfo($_FILES["photo"]["name"], PATHINFO_EXTENSION);
    $filename = "garden_" . $gardenId . "_" . time() . "." . $ext;
    $target = $dir . $filename;

    if (!move_uploaded_file($_FILES["photo"]["tmp_name"], $target)) {
      http_response_code(500);
      echo json_encode(["status"=>"error","message"=>"Falha ao guardar imagem"]);
      exit();
    }
    $photoPath = "uploads/gardens/" . $filename;
  }

  if ($photoPath !== null) {
    $stmt = $conn->prepare("
      UPDATE gardens
      SET name=?, location=?, description=?, motivation=?, photo_url=?
      WHERE id=?
    ");
    $stmt->bind_param("sssssi", $name, $location, $description, $motivation, $photoPath, $gardenId);
  } else {
    $stmt = $conn->prepare("
      UPDATE gardens
      SET name=?, location=?, description=?, motivation=?
      WHERE id=?
    ");
    $stmt->bind_param("ssssi", $name, $location, $description, $motivation, $gardenId);
  }

  $stmt->execute();
  $stmt->close();

  echo json_encode(["status"=>"success","message"=>"Horta atualizada"]);
  $conn->close();

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status"=>"error","message"=>$e->getMessage()]);
}
