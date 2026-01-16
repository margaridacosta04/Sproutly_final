<?php
error_reporting(E_ALL);
ini_set('display_errors', 0);
ini_set('log_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

header('Content-Type: application/json; charset=utf-8');

try {
    $conn = new mysqli("localhost", "root", "", "sproutly_db");
    $conn->set_charset("utf8mb4");

    $userId = intval($_POST["user_id"] ?? 0);
    $bio = trim($_POST["bio"] ?? "");

    if ($userId <= 0) {
        http_response_code(400);
        echo json_encode(["status"=>"error","message"=>"user_id em falta"], JSON_UNESCAPED_UNICODE);
        exit;
    }

    // confirmar user existe
    $chk = $conn->prepare("SELECT id FROM users WHERE id=? LIMIT 1");
    $chk->bind_param("i", $userId);
    $chk->execute();
    $u = $chk->get_result()->fetch_assoc();
    $chk->close();

    if (!$u) {
        http_response_code(404);
        echo json_encode(["status"=>"error","message"=>"Utilizador não encontrado"], JSON_UNESCAPED_UNICODE);
        exit;
    }

    // upload opcional
    $profileImageUrl = null;

    if (isset($_FILES["photo"]) && $_FILES["photo"]["error"] === UPLOAD_ERR_OK) {
        $uploadDir = __DIR__ . "/uploads/avatars/";
        if (!is_dir($uploadDir)) mkdir($uploadDir, 0777, true);

        $ext = pathinfo($_FILES["photo"]["name"], PATHINFO_EXTENSION);
        $ext = preg_replace('/[^a-zA-Z0-9]/', '', $ext);
        if ($ext === "") $ext = "jpg";

        $filename = "avatar_u{$userId}_" . time() . "_" . mt_rand(1000,9999) . "." . $ext;
        $dest = $uploadDir . $filename;

        if (!move_uploaded_file($_FILES["photo"]["tmp_name"], $dest)) {
            throw new Exception("Falha ao guardar imagem.");
        }

        $profileImageUrl = "uploads/avatars/" . $filename; // caminho relativo
    }

    // update (se não veio foto, mantém a atual)
    if ($profileImageUrl !== null) {
        $stmt = $conn->prepare("UPDATE users SET bio=?, profile_image_url=? WHERE id=?");
        $stmt->bind_param("ssi", $bio, $profileImageUrl, $userId);
    } else {
        $stmt = $conn->prepare("UPDATE users SET bio=? WHERE id=?");
        $stmt->bind_param("si", $bio, $userId);
    }
    $stmt->execute();

    echo json_encode([
        "status" => "success",
        "message" => "Perfil atualizado",
        "profile_image_url" => $profileImageUrl
    ], JSON_UNESCAPED_UNICODE);

} catch (Throwable $e) {
    http_response_code(500);
    echo json_encode([
        "status" => "error",
        "where" => "update_profile.php",
        "message" => $e->getMessage(),
        "file" => basename($e->getFile()),
        "line" => $e->getLine()
    ], JSON_UNESCAPED_UNICODE);
}
