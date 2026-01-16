<?php
header("Content-Type: application/json; charset=UTF-8");
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  $raw = file_get_contents("php://input");
  $data = json_decode($raw, true);

  if (!is_array($data)) {
    http_response_code(400);
    echo json_encode(["status"=>"error", "message"=>"JSON inválido"]);
    exit();
  }

  // Kotlin envia snake_case por causa do @SerializedName no JoinRequestBody
  $gardenId = isset($data["garden_id"]) ? intval($data["garden_id"]) : 0;
  $userId   = isset($data["user_id"]) ? intval($data["user_id"]) : 0;

  if ($gardenId <= 0 || $userId <= 0) {
    http_response_code(400);
    echo json_encode(["status"=>"error", "message"=>"garden_id/user_id inválidos"]);
    exit();
  }

  // Buscar dados do requester (para preencher requester_name/email/etc)
  $stmt = $conn->prepare("SELECT name, email FROM users WHERE id=? LIMIT 1");
  $stmt->bind_param("i", $userId);
  $stmt->execute();
  $u = $stmt->get_result()->fetch_assoc();
  $stmt->close();

  if (!$u) {
    http_response_code(404);
    echo json_encode(["status"=>"error", "message"=>"Utilizador não encontrado"]);
    exit();
  }

  $requesterName = $u["name"];
  $requesterEmail = $u["email"];

  // 1) Já é membro?
  $stmt = $conn->prepare("SELECT 1 FROM garden_members WHERE garden_id=? AND user_id=? LIMIT 1");
  $stmt->bind_param("ii", $gardenId, $userId);
  $stmt->execute();
  $isMember = $stmt->get_result()->num_rows > 0;
  $stmt->close();

  if ($isMember) {
    echo json_encode(["status"=>"success", "message"=>"Já és membro desta horta"]);
    exit();
  }

  // 2) Já existe pedido pendente?
  $stmt = $conn->prepare("SELECT id FROM join_requests WHERE garden_id=? AND requester_user_id=? AND status='PENDING' LIMIT 1");
  $stmt->bind_param("ii", $gardenId, $userId);
  $stmt->execute();
  $r = $stmt->get_result()->fetch_assoc();
  $stmt->close();

  if ($r) {
    echo json_encode(["status"=>"success", "message"=>"Já tens um pedido pendente"]);
    exit();
  }

  // 3) Inserir join request (alinhado com colunas reais)
  //    requester_age/objective/phone não existem na app -> mete defaults
  $age = 0;
  $objective = "";
  $phone = "";

  $stmt = $conn->prepare("
    INSERT INTO join_requests
      (garden_id, requester_user_id, requester_name, requester_age, objective, phone, email, status, decision_reason, reviewed_by, reviewed_at)
    VALUES
      (?, ?, ?, ?, ?, ?, ?, 'PENDING', NULL, NULL, NULL)
  ");
  $stmt->bind_param("iisssss", $gardenId, $userId, $requesterName, $age, $objective, $phone, $requesterEmail);
  $stmt->execute();
  $joinRequestId = $stmt->insert_id;
  $stmt->close();

  // 4) Notificar manager
  $stmt = $conn->prepare("SELECT manager_user_id, name FROM gardens WHERE id=? LIMIT 1");
  $stmt->bind_param("i", $gardenId);
  $stmt->execute();
  $g = $stmt->get_result()->fetch_assoc();
  $stmt->close();

  $managerId = $g ? intval($g["manager_user_id"]) : 0;
  $gardenName = $g ? $g["name"] : "Horta";

  if ($managerId > 0) {
    $title = "Pedido para entrar";
    $msg   = $requesterName . " pediu para se juntar à tua horta: " . $gardenName;

    $type = "ACTION"; // pelo teu screenshot está a usar ACTION
    $stmt = $conn->prepare("
      INSERT INTO notifications (user_id, title, message, type, related_garden_id, related_join_request_id, created_at)
      VALUES (?, ?, ?, ?, ?, ?, NOW())
    ");
    $stmt->bind_param("isssii", $managerId, $title, $msg, $type, $gardenId, $joinRequestId);
    $stmt->execute();
    $stmt->close();
  }

  echo json_encode(["status"=>"success", "message"=>"Pedido enviado"]);
  $conn->close();

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status"=>"error", "message"=>$e->getMessage()]);
}
