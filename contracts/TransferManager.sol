// SPDX-License-Identifier: MIT
pragma solidity ^0.4.25;
pragma experimental ABIEncoderV2;

/// @dev CopyrightRegistry 跨合约调用声明（仅声明用到的只读接口）
contract CopyrightRegistryLike {
    function isRegistered(string memory _fileHash) public view returns (bool);
}

/// @title 版权转让合约
/// @notice 管理版权所有权转让流程（发起→支付→确认）
/// @dev v2: 构造函数新增 CopyrightRegistry 地址，发起转让前跨合约校验作品已确权；
///      operator 权限分层；事件加 indexed
contract TransferManager {

    address public owner;
    address public copyrightRegistry;

    // 运营方授权的记账账户，owner 可增删
    mapping(address => bool) public operators;

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can call this function");
        _;
    }

    modifier onlyOperator() {
        require(msg.sender == owner || operators[msg.sender], "Caller is not an authorized operator");
        _;
    }

    constructor(address _copyrightRegistry) public {
        require(_copyrightRegistry != address(0), "Registry address cannot be zero");
        owner = msg.sender;
        copyrightRegistry = _copyrightRegistry;
    }

    // ======================== 权限治理 ========================

    event OperatorGranted(address indexed operator);
    event OperatorRevoked(address indexed operator);

    /// @notice 授权记账账户
    function grantOperator(address _operator) public onlyOwner {
        require(_operator != address(0), "Operator cannot be zero address");
        operators[_operator] = true;
        emit OperatorGranted(_operator);
    }

    /// @notice 吊销记账账户
    function revokeOperator(address _operator) public onlyOwner {
        operators[_operator] = false;
        emit OperatorRevoked(_operator);
    }

    /// @notice 查询某地址是否具备记账权限
    function isOperator(address _addr) public view returns (bool) {
        return _addr == owner || operators[_addr];
    }

    // ======================== 转让管理 ========================

    struct Transfer {
        uint256 id;
        string  fileHash;     // 关联作品哈希
        string  sellerDid;    // 卖方DID
        string  buyerDid;     // 买方DID
        uint256 price;        // 价格(分)
        string  payOrderNo;   // 支付宝订单号
        uint8   status;       // 0-待支付 1-已支付待确认 2-已完成 3-已取消
        uint256 createdAt;
        uint256 completedAt;
        bool    exists;
    }

    uint256 private nextId = 1;
    mapping(uint256 => Transfer) private transfers;
    mapping(string => uint256[]) private workTransfers;

    event TransferCreated(uint256 indexed id, bytes32 indexed fileHashKey, string fileHash, string sellerDid, string buyerDid, uint256 price);
    event TransferPaid(uint256 indexed id, string payOrderNo);
    event TransferCompleted(uint256 indexed id, uint256 completedAt);
    event TransferCancelled(uint256 indexed id);

    /// @notice 发起转让
    /// @dev 跨合约校验：作品必须已在 CopyrightRegistry 完成确权
    function createTransfer(
        string memory _fileHash,
        string memory _sellerDid,
        string memory _buyerDid,
        uint256 _price
    ) public onlyOperator returns (uint256) {
        require(bytes(_fileHash).length > 0, "File hash cannot be empty");
        require(_price > 0, "Price must be positive");
        require(CopyrightRegistryLike(copyrightRegistry).isRegistered(_fileHash), "Work not registered in CopyrightRegistry");

        uint256 id = nextId++;
        transfers[id] = Transfer({
            id:          id,
            fileHash:    _fileHash,
            sellerDid:   _sellerDid,
            buyerDid:    _buyerDid,
            price:       _price,
            payOrderNo:  "",
            status:      0,
            createdAt:   block.timestamp,
            completedAt: 0,
            exists:      true
        });
        workTransfers[_fileHash].push(id);

        emit TransferCreated(id, keccak256(abi.encodePacked(_fileHash)), _fileHash, _sellerDid, _buyerDid, _price);
        return id;
    }

    /// @notice 标记已支付（后端收到支付宝回调后调用）
    function markPaid(uint256 _id, string memory _payOrderNo) public onlyOperator {
        require(transfers[_id].exists, "Transfer not found");
        require(transfers[_id].status == 0, "Transfer not pending payment");
        transfers[_id].status = 1;
        transfers[_id].payOrderNo = _payOrderNo;
        emit TransferPaid(_id, _payOrderNo);
    }

    /// @notice 确认转让完成（权属变更）
    function confirm(uint256 _id) public onlyOperator {
        require(transfers[_id].exists, "Transfer not found");
        require(transfers[_id].status == 1, "Transfer not paid");
        transfers[_id].status = 2;
        transfers[_id].completedAt = block.timestamp;
        emit TransferCompleted(_id, block.timestamp);
    }

    /// @notice 取消转让
    function cancel(uint256 _id) public onlyOperator {
        require(transfers[_id].exists, "Transfer not found");
        require(transfers[_id].status <= 1, "Transfer cannot be cancelled");
        transfers[_id].status = 3;
        emit TransferCancelled(_id);
    }

    /// @notice 查询转让详情
    function query(uint256 _id) public view
        returns (string memory, string memory, string memory, uint256, string memory, uint8, uint256, uint256)
    {
        require(transfers[_id].exists, "Transfer not found");
        Transfer storage t = transfers[_id];
        return (t.fileHash, t.sellerDid, t.buyerDid, t.price,
                t.payOrderNo, t.status, t.createdAt, t.completedAt);
    }

    /// @notice 获取作品的所有转让ID
    function getTransfersByWork(string memory _fileHash) public view returns (uint256[] memory) {
        return workTransfers[_fileHash];
    }
}
