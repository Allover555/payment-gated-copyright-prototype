// SPDX-License-Identifier: MIT
pragma solidity ^0.4.25;
pragma experimental ABIEncoderV2;

/// @dev CopyrightRegistry 跨合约调用声明（仅声明用到的只读接口）
contract CopyrightRegistryLike {
    function isRegistered(string memory _fileHash) public view returns (bool);
}

/// @title 版本记录合约
/// @notice 记录作品的版本变更历史（支持创作工具插件上链）
/// @dev v2: 构造函数新增 CopyrightRegistry 地址。版本记录可先于正式确权产生
///      （创作过程中插件即时记录），故不做硬性校验，提供 isWorkAnchored 软关联查询；
///      operator 权限分层；事件加 indexed
contract VersionRecord {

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

    // ======================== 版本记录 ========================

    struct Version {
        uint256 versionNo;    // 版本号
        string  fileHash;     // 该版本文件哈希
        string  ipfsCid;      // IPFS CID
        string  source;       // 来源: web/word/ps/pr
        uint256 timestamp;    // 记录时间
    }

    // workHash => Version数组
    mapping(string => Version[]) private versions;

    event VersionAdded(bytes32 indexed workHashKey, string workHash, uint256 versionNo, string fileHash, string source, uint256 timestamp);

    /// @notice 添加版本记录
    function addVersion(
        string memory _workHash,
        string memory _fileHash,
        string memory _ipfsCid,
        string memory _source
    ) public onlyOperator returns (uint256) {
        require(bytes(_workHash).length > 0, "Work hash cannot be empty");
        require(bytes(_fileHash).length > 0, "File hash cannot be empty");

        uint256 versionNo = versions[_workHash].length + 1;

        versions[_workHash].push(Version({
            versionNo: versionNo,
            fileHash:  _fileHash,
            ipfsCid:   _ipfsCid,
            source:    _source,
            timestamp: block.timestamp
        }));

        emit VersionAdded(keccak256(abi.encodePacked(_workHash)), _workHash, versionNo, _fileHash, _source, block.timestamp);
        return versionNo;
    }

    /// @notice 作品是否已在 CopyrightRegistry 完成正式确权（软关联）
    function isWorkAnchored(string memory _workHash) public view returns (bool) {
        return CopyrightRegistryLike(copyrightRegistry).isRegistered(_workHash);
    }

    /// @notice 查询某个版本
    function getVersion(string memory _workHash, uint256 _versionNo) public view
        returns (uint256, string memory, string memory, string memory, uint256)
    {
        require(_versionNo > 0 && _versionNo <= versions[_workHash].length, "Version not found");
        Version storage v = versions[_workHash][_versionNo - 1];
        return (v.versionNo, v.fileHash, v.ipfsCid, v.source, v.timestamp);
    }

    /// @notice 获取作品的版本总数
    function getVersionCount(string memory _workHash) public view returns (uint256) {
        return versions[_workHash].length;
    }

    /// @notice 获取最新版本
    function getLatestVersion(string memory _workHash) public view
        returns (uint256, string memory, string memory, string memory, uint256)
    {
        uint256 count = versions[_workHash].length;
        require(count > 0, "No versions found");
        Version storage v = versions[_workHash][count - 1];
        return (v.versionNo, v.fileHash, v.ipfsCid, v.source, v.timestamp);
    }
}
