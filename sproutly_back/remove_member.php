<?php
header("Content-Type: application/json; charset=UTF-8");
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  $data = json_decode(file_get_contents("php://input"), true);
  if (!is_array($data)) { http_response_code(400); echo json_encode(["status"=>"error","message"=>"JSON inválido"]); exit(); }

  $gardenId = intval($data["gardenId"] ?? 0);
  $managerId = intval($data["managerUserId"] ?? 0);
  $memberId = intval($data["memberUserId"] ?? 0);
  $reason = trim($data["reason"] ?? "");

  if ($gardenId<=0 || $managerId<=0 || $memberId<=0) {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"Parâmetros inválidos"]);
    exit();
  }

  // verificar manager
  $stmt = $conn->prepare("SELECT manager_user_id, name FROM gardens WHERE id=? LIMIT 1");
  $stmt->bind_param("i", $gardenId);
  $stmt->execute();
  $g = $stmt->get_result()->fetch_assoc();
  $stmt->close();

  if (!$g) { http_response_code(404); echo json_encode(["status"=>"error","message"=>"Horta não encontrada"]); exit(); }
  if (intval($g["manager_user_id"]) !== $managerId) { http_response_code(403); echo json_encode(["status"=>"error","message"=>"Sem permissões"]); exit(); }

  // impedir remover o próprio gestor
  if ($memberId === $managerId) {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"O gestor não pode remover-se a si próprio"]);
    exit();
  }

  // verificar se é membro
  $stmt = $conn->prepare("SELECT 1 FROM garden_members WHERE garden_id=? AND user_id=? LIMIT 1");
  $stmt->bind_param("ii", $gardenId, $memberId);
  $stmt->execute();
  $isMember = $stmt->get_result()->num_rows > 0;
  $stmt->close();

  if (!$isMember) { echo json_encode(["status"=>"success","message"=>"Utilizador já não é membro"]); exit(); }

  // remover
  $stmt = $conn->prepare("DELETE FROM garden_members WHERE garden_id=? AND user_id=?");
  $stmt->bind_param("ii", $gardenId, $memberId);
  $stmt->execute();
  $stmt->close();

  // notificar membro removido
  $title = "Removido da horta";
  $msg = "Foste removido da horta: " . $g["name"];
  if ($reason !== "") $msg .= ". Motivo: " . $reason;

  // tua tabela notifications: (user_id, title, message, type, related_garden_id, related_join_request_id, created_at)
  $type = "ACTION";
  $nullJoin = NULL;

  $stmt = $conn->prepare("
    INSERT INTO notifications (user_id, title, message, type, related_garden_id, related_join_request_id, created_at)
    VALUES (?, ?, ?, ?, ?, ?, NOW())
  ");
  // bind NULL como i? -> usa variável e passa 0 se a coluna aceitar NULL; se aceitar NULL, faz bind como 'i' com null não funciona.
  // solução simples: inserir NULL direto no SQL:
  $stmt->close();

  $stmt = $conn->prepare("
    INSERT INTO notifications (user_id, title, message, type, related_garden_id, related_join_request_id, created_at)
    VALUES (?, ?, ?, ?, ?, NULL, NOW())
  ");
  $stmt->bind_param("isssi", $memberId, $title, $msg, $type, $gardenId);
  $stmt->execute();
  $stmt->close();

  echo json_encode(["status"=>"success","message"=>"Membro removido"]);

  $conn->close();

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status"=>"error","message"=>$e->getMessage()]);
}
