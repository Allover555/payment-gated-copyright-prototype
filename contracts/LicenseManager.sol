// SPDX-License-Identifier: MIT
pragma solidity ^0.4.25;
pragma experimental ABIEncoderV2;

/// @dev CopyrightRegistry 跨合约调用声明（仅声明用到的只读接口）
contract CopyrightRegistryLike {
    function isRegistered(string memory _fileHash) public view returns (bool);
}

/// @title 授权许可合约
/// @notice 管理版权授权（独占/非独占/按次/按期）
/// @dev v2: 创建授权前跨合约校验作品已确权；operator 权限分层；
///      getEffectiveStatus 按链上时间实时判定过期，不依赖手动改状态；事件加 indexed
contract LicenseManager {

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

    // ======================== 授权管理 ========================

    struct License {
        uint256 id;
        string  fileHash;      // 关联作品哈希
        string  licensorDid;   // 授权方DID
        string  licenseeDid;   // 被授权方DID
        uint8   licenseType;   // 1-独占 2-非独占 3-按次 4-按期
        uint256 maxUses;       // 按次-最大使用次数
        uint256 startDate;     // 授权开始(时间戳)
        uint256 endDate;       // 授权结束(时间戳)
        uint8   status;        // 0-待审批 1-生效 2-已过期 3-已撤销
        uint256 createdAt;
        bool    exists;
    }

    uint256 private nextId = 1;
    mapping(uint256 => License) private licenses;
    // fileHash => licenseId列表
    mapping(string => uint256[]) private workLicenses;

    event LicenseCreated(uint256 indexed id, bytes32 indexed fileHashKey, string fileHash, string licensorDid, string licenseeDid, uint8 licenseType);
    event LicenseApproved(uint256 indexed id);
    event LicenseRevoked(uint256 indexed id);

    /// @notice 创建授权
    /// @dev 跨合约校验：作品必须已在 CopyrightRegistry 完成确权
    function createLicense(
        string memory _fileHash,
        string memory _licensorDid,
        string memory _licenseeDid,
        uint8 _licenseType,
        uint256 _maxUses,
        uint256 _startDate,
        uint256 _endDate
    ) public onlyOperator returns (uint256) {
        require(bytes(_fileHash).length > 0, "File hash cannot be empty");
        require(_licenseType >= 1 && _licenseType <= 4, "Invalid license type");
        require(CopyrightRegistryLike(copyrightRegistry).isRegistered(_fileHash), "Work not registered in CopyrightRegistry");

        uint256 id = nextId++;
        licenses[id] = License({
            id:          id,
            fileHash:    _fileHash,
            licensorDid: _licensorDid,
            licenseeDid: _licenseeDid,
            licenseType: _licenseType,
            maxUses:     _maxUses,
            startDate:   _startDate,
            endDate:     _endDate,
            status:      0,
            createdAt:   block.timestamp,
            exists:      true
        });
        workLicenses[_fileHash].push(id);

        emit LicenseCreated(id, keccak256(abi.encodePacked(_fileHash)), _fileHash, _licensorDid, _licenseeDid, _licenseType);
        return id;
    }

    /// @notice 审批通过
    function approve(uint256 _id) public onlyOperator {
        require(licenses[_id].exists, "License not found");
        require(licenses[_id].status == 0, "License not pending");
        licenses[_id].status = 1;
        emit LicenseApproved(_id);
    }

    /// @notice 撤销授权
    function revoke(uint256 _id) public onlyOperator {
        require(licenses[_id].exists, "License not found");
        require(licenses[_id].status == 1, "License not active");
        licenses[_id].status = 3;
        emit LicenseRevoked(_id);
    }

    /// @notice 查询授权详情（返回存储状态，与 v1 兼容）
    function query(uint256 _id) public view
        returns (string memory, string memory, string memory, uint8, uint256, uint256, uint256, uint8, uint256)
    {
        require(licenses[_id].exists, "License not found");
        License storage l = licenses[_id];
        return (l.fileHash, l.licensorDid, l.licenseeDid, l.licenseType,
                l.maxUses, l.startDate, l.endDate, l.status, l.createdAt);
    }

    /// @notice 实时有效状态：生效中但已过授权期的，按链上时间自动判定为已过期
    /// @return 0-待审批 1-生效 2-已过期 3-已撤销
    function getEffectiveStatus(uint256 _id) public view returns (uint8) {
        require(licenses[_id].exists, "License not found");
        License storage l = licenses[_id];
        if (l.status == 1 && l.endDate > 0 && block.timestamp > l.endDate) {
            return 2;
        }
        return l.status;
    }

    /// @notice 授权当前是否处于可用窗口（已生效 且 在起止时间内）
    function isActive(uint256 _id) public view returns (bool) {
        if (!licenses[_id].exists) return false;
        License storage l = licenses[_id];
        if (l.status != 1) return false;
        if (l.startDate > 0 && block.timestamp < l.startDate) return false;
        if (l.endDate > 0 && block.timestamp > l.endDate) return false;
        return true;
    }

    /// @notice 获取作品的所有授权ID
    function getLicensesByWork(string memory _fileHash) public view returns (uint256[] memory) {
        return workLicenses[_fileHash];
    }
}
