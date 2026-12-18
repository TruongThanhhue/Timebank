-- Dành cho worker đọc trực tiếp từ RPC tin cậy. Chỉ nhận giao dịch trực tiếp
-- từ issuer tới SkillRegistry.sol, một sự kiện duy nhất trong mỗi giao dịch.
CREATE FUNCTION tb.hex_quantity(v text) RETURNS bigint
LANGUAGE plpgsql IMMUTABLE AS $$
DECLARE result bigint;
BEGIN
    IF v IS NULL OR v !~ '^0x(0|[1-9a-f][0-9a-f]{0,15})$' THEN
        RAISE EXCEPTION 'INVALID_QUANTITY';
    END IF;
    result := ('x'||lpad(substr(v,3),16,'0'))::bit(64)::bigint;
    IF result<0 THEN RAISE EXCEPTION 'QUANTITY_OVERFLOW'; END IF;
    RETURN result;
END $$;

CREATE FUNCTION tb.import_receipt(p_expected_tx text,p_chain text,p_tip text,
                                  p_block_hash text,p_receipt jsonb)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    ev jsonb := p_receipt #> '{logs,0}';
    digest text := ev #>> '{topics,0}';
    tag text;
    height bigint;
BEGIN
    IF p_expected_tx IS NULL OR p_receipt->>'transactionHash' IS DISTINCT FROM p_expected_tx
       OR p_receipt->>'status' IS DISTINCT FROM '0x1'
       OR p_block_hash IS NULL OR p_receipt->>'blockHash' IS DISTINCT FROM p_block_hash
       OR ev->>'blockHash' IS DISTINCT FROM p_block_hash
       OR ev->>'blockNumber' IS DISTINCT FROM p_receipt->>'blockNumber'
       OR ev->>'transactionHash' IS DISTINCT FROM p_expected_tx
       OR ev->>'address' IS DISTINCT FROM p_receipt->>'to'
       OR ev->>'removed' IS DISTINCT FROM 'false'
       OR jsonb_array_length(p_receipt->'logs') IS DISTINCT FROM 1
       OR jsonb_array_length(ev->'topics') IS DISTINCT FROM 1
       OR digest IS NULL OR digest !~ '^0x[0-9a-f]{64}$'
    THEN RAISE EXCEPTION 'INVALID_RECEIPT'; END IF;
    tag := CASE ev->>'data'
        WHEN '0x'||repeat('0',64) THEN 'ISSUED'
        WHEN '0x'||repeat('0',63)||'1' THEN 'REVOKED' END;
    IF tag IS NULL THEN RAISE EXCEPTION 'INVALID_LOG'; END IF;
    height := hex_quantity(p_receipt->>'blockNumber');
    RETURN confirm_event(decode(substr(digest,3),'hex'),tag,hex_quantity(p_chain),
        p_receipt->>'to',p_receipt->>'from',p_expected_tx,hex_quantity(ev->>'logIndex')::integer,
        height,p_block_hash,(hex_quantity(p_tip)-height+1)::integer);
END $$;

REVOKE ALL ON FUNCTION tb.hex_quantity(text),tb.import_receipt(text,text,text,text,jsonb) FROM PUBLIC;
