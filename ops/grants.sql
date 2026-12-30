-- Chạy bằng chủ sở hữu migration. Các vai trò NOLOGIN do DBA tạo trước.
-- Mỗi dịch vụ dùng tài khoản riêng, không là chủ bảng và không được thừa kế vai trò khác.
GRANT USAGE ON SCHEMA tb TO tb_chatbot,tb_backend,tb_reviewer,tb_chain,tb_judge,tb_timer,tb_indexer;
GRANT EXECUTE ON FUNCTION tb.search(text,text,text,text,bigint,text,real[],integer) TO tb_chatbot;
GRANT EXECUTE ON FUNCTION tb.tool_request(text,text),tb.tool_reply(text,jsonb,text,real[]) TO tb_chatbot;

-- V13. Remove legacy write permissions on upgrades too.
REVOKE EXECUTE ON FUNCTION tb.request_proof(uuid,text,integer,uuid,bytea,timestamptz) FROM tb_backend;
GRANT USAGE ON SCHEMA tb TO tb_signer;
GRANT SELECT ON tb.proof_source,tb.proof_history TO tb_signer;
GRANT EXECUTE ON FUNCTION tb.append_proof(uuid,uuid,bigint,text,uuid,text,bigint,text,bytea,bytea,bytea),
    tb.verified_job(bytea,uuid,uuid,uuid,uuid,text) TO tb_signer;

GRANT EXECUTE ON FUNCTION
    tb.apply_for_job(uuid,uuid),tb.hold(uuid,uuid,uuid,uuid,text),
    tb.issue_checkin(uuid,uuid),tb.use_checkin(uuid,uuid,uuid,text),
    tb.progress(uuid,uuid,uuid,text,uuid),tb.finish(uuid,uuid,uuid,text) TO tb_backend;
GRANT SELECT ON tb.skill,tb.job,tb.verified_skill TO tb_backend;

-- F01 và F09 sau V9. Trigger mở ví chạy với quyền chủ sở hữu.
-- F11. Chỉ backend truy cập bản gốc đã mã hóa. Nhật ký chỉ được ghi thêm.
GRANT SELECT, INSERT (id,owner_id,title,skill_code,is_public), UPDATE (is_public) ON tb.credential_document TO tb_backend;
GRANT SELECT, INSERT ON tb.credential_file TO tb_backend;
GRANT SELECT ON tb.latest_redaction TO tb_backend;
-- V50. Lịch sử đồng ý chia sẻ của V14 chỉ còn để tra cứu, chủ bật tắt bằng cột is_public ở trên.
REVOKE ALL ON tb.profile_consent FROM tb_backend;
REVOKE INSERT (requested_level) ON tb.credential_document FROM tb_backend;
REVOKE INSERT (document_id,owner_id,version_id,proof_id,proof_seq,change_no,enabled) ON tb.profile_consent FROM tb_backend;
GRANT SELECT, INSERT ON tb.redaction_version,tb.redaction_page,tb.redaction_seen,
    tb.redaction_submission,tb.redaction_decision TO tb_backend;
GRANT INSERT (actor_id,document_id,action,allowed) ON tb.credential_access_log TO tb_backend;

GRANT INSERT (id) ON tb.member TO tb_backend;
GRANT SELECT, INSERT (id,email,password_hash,created_at),
    UPDATE (password_hash) ON tb.account TO tb_backend;
-- Vai trò (PR07): ứng dụng chỉ ĐỌC tb.account.role (SELECT cả bảng). Không có INSERT/UPDATE cột role
-- hay UPDATE session_stamp. V51 chỉ tạo tài khoản mới khi người thực hiện là ADMIN đang hoạt động.
GRANT EXECUTE ON FUNCTION tb.create_admin_account(uuid,uuid,text,text) TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.remove_admin(uuid,uuid) TO tb_backend;
GRANT SELECT, INSERT(sender_id,recipient_id,body) ON tb.admin_message TO tb_backend;
GRANT SELECT, INSERT, UPDATE (used_at) ON tb.password_reset_token TO tb_backend;
GRANT SELECT, INSERT (member_id,display_name),
    UPDATE (display_name,bio,preferred_mode,preferred_skill,show_employer,updated_at)
    ON tb.member_profile TO tb_backend;
GRANT SELECT, INSERT, UPDATE (self_declared_level), DELETE ON tb.member_skill TO tb_backend;

REVOKE EXECUTE ON FUNCTION tb.review_proof(uuid,uuid,boolean),tb.suspend_proof(uuid,text) FROM tb_reviewer;
REVOKE SELECT ON tb.credential,tb.review FROM tb_reviewer;
GRANT SELECT ON tb.pending_anchor,tb.chain_event,tb.registry TO tb_chain;
REVOKE SELECT(id,commitment,registry_id) ON tb.credential FROM tb_chain;
REVOKE EXECUTE ON FUNCTION tb.import_receipt(text,text,text,text,jsonb),
    tb.suspend_proof(uuid,text) FROM tb_chain;

GRANT EXECUTE ON FUNCTION tb.arbitrate(uuid,uuid,uuid,uuid,bigint) TO tb_judge;
GRANT EXECUTE ON FUNCTION tb.release_due() TO tb_timer;
GRANT SELECT ON tb.embedding_queue TO tb_indexer;
GRANT EXECUTE ON FUNCTION tb.save_embedding(uuid,uuid,text,real[]) TO tb_indexer;

GRANT EXECUTE ON FUNCTION tb.issue_chat_ticket(uuid) TO tb_backend;
GRANT SELECT ON tb.skill TO tb_chatbot;
GRANT EXECUTE ON FUNCTION tb.match_suggestions(uuid,text,jsonb,text,real[]),
    tb.use_chat_ticket(uuid),tb.chat_home(uuid),tb.chat_read(uuid,uuid),
    tb.chat_save(uuid,uuid,integer,jsonb,jsonb),tb.chat_delete(uuid,uuid),
    tb.chat_cleanup(),tb.chat_calendar(uuid,uuid,timestamptz,timestamptz) TO tb_chatbot;

-- F04: giữ quyền tối thiểu, không cần đọc/ghi bảng contract, escrow.
GRANT SELECT, INSERT, DELETE ON tb.availability TO tb_backend;
GRANT SELECT, INSERT, UPDATE(status,starts_at,ends_at,updated_at,version,change_author,change_start,change_end,
    requester_done,recipient_done) ON tb.booking TO tb_backend;
GRANT INSERT ON tb.booking_event TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.scheduling_lock(uuid,uuid),
    tb.scheduling_common_free(uuid,uuid,timestamptz,timestamptz,uuid) TO tb_backend;

-- F12. Chỉ tạo đơn qua hàm giữ suất và cổng V1 hoặc V13 trong cùng giao dịch.
GRANT SELECT ON tb.job_board,tb.job_submission TO tb_backend;
GRANT INSERT(id,employer_id,title,description,skill_code,required_level,work_mode,price,max_applicants,deadline),
      UPDATE(title,description,skill_code,required_level,work_mode,price,max_applicants,deadline,open,revision)
      ON tb.job TO tb_backend;
GRANT UPDATE(status) ON tb.job_submission TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.job_daily_limit(),tb.job_search_key(text) TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.reserve_job_application(uuid,uuid,integer,text) TO tb_backend,tb_signer;

-- F06: chỉ đọc ví và sổ của thành viên được truyền vào.
GRANT SELECT ON tb.wallet TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.member_ledger(uuid) TO tb_backend;
-- F06: đọc số dư và sao kê; ghi sổ vẫn chỉ qua hàm.
GRANT SELECT ON tb.wallet,tb.posting,tb.command TO tb_backend;

-- F02, F07, F15
GRANT SELECT ON tb.rating,tb.notification,tb.application,tb.member_skill,tb.job TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.rate(uuid,uuid,integer,text,text) TO tb_backend;
GRANT SELECT ON tb.rating_board TO tb_backend;
GRANT UPDATE(hidden_by) ON tb.rating TO tb_backend; -- F07 chỉ ẩn được nhận xét, không sửa được số sao
GRANT EXECUTE ON FUNCTION tb.report_contract(uuid,uuid,text) TO tb_backend;
GRANT SELECT ON tb.reward,tb.report,tb.ruling TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.redeem(uuid,uuid,uuid),tb.admin_resolve(uuid,uuid,uuid,bigint,text) TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.submit_file(uuid,uuid,uuid,bytea),tb.issue_otp(uuid,uuid),
    tb.use_otp(uuid,uuid,uuid,text),tb.suspects(uuid),tb.release_due() TO tb_backend;
GRANT SELECT ON tb.evidence_file,tb.contract TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.clone_hints(uuid) TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.reverse_command(uuid,uuid,uuid,text),tb.member_summary(uuid) TO tb_backend;
-- F03. Nội dung tin nhắn không được sửa, chỉ trạng thái đề xuất được cập nhật.
GRANT SELECT, INSERT(room_id,sender_id,body,hours,price,starts_at,status), UPDATE(status)
    ON tb.negotiation_message TO tb_backend;

-- F13. Chỉ đọc bảng ký quỹ. Tiền vẫn chỉ đổi qua tb.hold và tb.finish.
GRANT SELECT ON tb.escrow_board,tb.job_schedule TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.agreed_price(uuid,uuid) TO tb_backend;

-- V30. Hạn mức thuê, xác minh email kèm coin chào mừng, hủy tài khoản.
GRANT EXECUTE ON FUNCTION tb.hiring_limit(uuid),tb.confirm_email(uuid),tb.close_account(uuid) TO tb_backend;

-- V31. Kiểm tra bằng chứng và mở tranh chấp.
GRANT EXECUTE ON FUNCTION tb.has_evidence(uuid),tb.open_dispute(uuid,uuid,uuid,text) TO tb_backend;

-- V32. Điều khoản đã chốt: app chỉ được đọc và chốt, không sửa.
GRANT SELECT ON tb.agreement TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.terms_of(uuid),tb.terms_hash(jsonb),tb.sign_terms(uuid) TO tb_backend;

-- V37. F04 hỏi ca đã ký quỹ qua hàm, vẫn không đọc thẳng bảng hợp đồng và ký quỹ.
-- can_auto_release được gọi trong view tb.escrow_board, giống has_evidence.
GRANT EXECUTE ON FUNCTION tb.contract_busy(uuid,timestamptz,timestamptz),tb.can_auto_release(uuid) TO tb_backend;

-- F14. Giờ nộp kết quả, đọc được cả khi hợp đồng chuyển sang duyệt tay.
GRANT SELECT ON tb.contract_submission_time TO tb_backend;

-- F02. Chỉ đọc cặp đủ điều kiện, bật/tắt gợi ý của mình và ghi lời mời.
GRANT SELECT ON tb.match_pair,tb.reputation TO tb_backend;
GRANT SELECT, INSERT(job_id,worker_id) ON tb.job_invite TO tb_backend;
GRANT UPDATE(open_to_work) ON tb.member_profile TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.free_with(uuid,uuid[]),tb.find_jobs(text,uuid) TO tb_backend;

-- F05. App tạo quà, thêm hàng, ẩn quà và đánh dấu đã trao. Đổi quà, hoàn TimeCoin chỉ qua hàm. Giá quà không có quyền sửa.
GRANT INSERT(name,description,cost,stock,per_member,expires_at), UPDATE(stock,active) ON tb.reward TO tb_backend;
GRANT SELECT, UPDATE(status,handled_by) ON tb.redemption TO tb_backend;
GRANT SELECT ON tb.reversal TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.gift_coins(uuid) TO tb_backend;

-- F08. Không được sửa/xóa lịch sử hoặc tự đặt trạng thái, phân công, loại tranh chấp.
GRANT INSERT(reporter_id,target_id,booking_id,job_id,contract_id,category,reason) ON tb.report TO tb_backend;
GRANT SELECT ON tb.report_event TO tb_backend;
GRANT SELECT,INSERT ON tb.report_image TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.change_report(uuid,uuid,integer,text,text,bigint,bigint,numeric,boolean),tb.can_claim(tb.report) TO tb_backend;
-- F10. Không cấp quyền trực tiếp lên chat_thread, service_offer, job_schedule hoặc search_doc.
GRANT SELECT ON tb.help_doc,tb.dictionary,tb.open_title,tb.assistant_contracts,tb.embedding_queue TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.rankings(text,uuid[],text,text[],float8[],text,real[]),tb.save_embedding(uuid,uuid,text,real[]),
    tb.assistant_jobs(uuid,jsonb),tb.assistant_people(uuid,jsonb),tb.assistant_calendar(uuid),tb.assistant_threads(uuid),
    tb.assistant_slot(uuid,uuid,timestamptz,timestamptz),tb.assistant_slot(uuid,uuid),tb.assistant_offer(uuid,text,text,text,bigint,boolean,boolean),
    tb.assistant_offers(uuid),tb.chat_read(uuid,uuid),tb.chat_save(uuid,uuid,integer,jsonb,jsonb),tb.chat_delete(uuid,uuid),tb.chat_cleanup() TO tb_backend;
-- F15. Chỉ các hàm kiểm tra người nhận được đổi trạng thái đã đọc.
GRANT EXECUTE ON FUNCTION tb.read_notice(uuid,bigint),tb.read_inbox(uuid,bigint),
    tb.send_reminders(),tb.risk_pairs(uuid),tb.scan_risks(),tb.risk_alerts(uuid),
    tb.review_alert(uuid,uuid,text,text) TO tb_backend;
-- V49. Vị trí việc làm, đổi email, giờ bận tự động, xử phạt, trạng thái trực tuyến.
GRANT INSERT(latitude,longitude),UPDATE(latitude,longitude) ON tb.job TO tb_backend;
GRANT UPDATE(new_email) ON tb.account TO tb_backend;
GRANT SELECT,INSERT,UPDATE ON tb.presence TO tb_backend;
GRANT EXECUTE ON FUNCTION tb.change_email(uuid),tb.work_calendar(uuid),tb.can_agree(uuid,bigint),tb.unlock_account(uuid,uuid),
    tb.handle_alert(uuid,uuid,uuid,bigint,numeric,boolean,text),tb.traded_hours(uuid) TO tb_backend;
-- V50. Ảnh hồ sơ, CV và việc đã làm, đã đăng.
GRANT SELECT,DELETE,INSERT(member_id,kind,bytes),UPDATE(bytes,updated_at) ON tb.member_media TO tb_backend;
GRANT SELECT ON tb.member_work,tb.sent_cv,tb.member_resume TO tb_backend;
GRANT INSERT(with_profile) ON tb.negotiation_message TO tb_backend;
