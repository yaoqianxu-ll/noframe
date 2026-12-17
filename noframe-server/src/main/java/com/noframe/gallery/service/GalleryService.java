package com.noframe.gallery.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.gallery.dto.AlbumRequest;
import com.noframe.gallery.dto.PhotoRequest;
import com.noframe.gallery.entity.BlogAlbum;
import com.noframe.gallery.entity.BlogPhoto;
import com.noframe.gallery.mapper.BlogAlbumMapper;
import com.noframe.gallery.mapper.BlogPhotoMapper;
import com.noframe.gallery.vo.AlbumDetailVO;
import com.noframe.gallery.vo.AlbumVO;
import com.noframe.gallery.vo.PhotoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * 相册服务：前台展示与后台管理的读写逻辑。
 */
@Service
@RequiredArgsConstructor
public class GalleryService {

    private final BlogAlbumMapper albumMapper;
    private final BlogPhotoMapper photoMapper;

    /**
     * 前台相册列表：仅展示 status=1 的相册，按排序值升序。
     */
    public List<AlbumVO> listPublicAlbums() {
        List<BlogAlbum> albums = albumMapper.selectList(new LambdaQueryWrapper<BlogAlbum>()
                .eq(BlogAlbum::getStatus, 1)
                .orderByAsc(BlogAlbum::getSort)
                .orderByAsc(BlogAlbum::getId));
        return albums.stream()
                .map(album -> toAlbumVO(album, countPhotos(album.getId())))
                .toList();
    }

    /**
     * 相册详情：按 slug 查询展示中的相册，并带出全部照片（按排序值升序）。
     */
    public AlbumDetailVO albumDetail(String slug) {
        BlogAlbum album = albumMapper.selectOne(new LambdaQueryWrapper<BlogAlbum>()
                .eq(BlogAlbum::getSlug, slug)
                .eq(BlogAlbum::getStatus, 1));
        if (album == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "相册不存在");
        }
        return toAlbumDetailVO(album);
    }

    /**
     * 后台相册详情：包含隐藏相册，供照片管理面板加载照片列表。
     */
    public AlbumDetailVO adminAlbumDetail(Long id) {
        return toAlbumDetailVO(getAlbumOrThrow(id));
    }

    /**
     * 后台相册列表：包含隐藏相册，带照片数量。
     */
    public List<AlbumVO> listAdminAlbums() {
        List<BlogAlbum> albums = albumMapper.selectList(new LambdaQueryWrapper<BlogAlbum>()
                .orderByAsc(BlogAlbum::getSort)
                .orderByAsc(BlogAlbum::getId));
        return albums.stream()
                .map(album -> toAlbumVO(album, countPhotos(album.getId())))
                .toList();
    }

    /**
     * 新建相册：slug 留空时基于标题生成，并保证全局唯一（冲突追加 -2 / -3 …）。
     */
    @Transactional
    public Long createAlbum(AlbumRequest request) {
        BlogAlbum album = new BlogAlbum();
        album.setTitle(request.getTitle().trim());
        album.setDescription(defaultString(request.getDescription()));
        album.setCover(defaultString(request.getCover()));
        album.setSort(request.getSort() == null ? 0 : request.getSort());
        album.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        // 优先使用传入 slug，否则依据标题生成
        String base = StringUtils.hasText(request.getSlug())
                ? slugify(request.getSlug())
                : slugify(request.getTitle());
        if (!StringUtils.hasText(base)) {
            base = "album";
        }
        album.setSlug(uniqueSlug(base, null));
        albumMapper.insert(album);
        return album.getId();
    }

    /**
     * 编辑相册：slug 变更时需校验唯一（排除自身）。
     */
    @Transactional
    public void updateAlbum(Long id, AlbumRequest request) {
        BlogAlbum album = getAlbumOrThrow(id);
        album.setTitle(request.getTitle().trim());
        album.setDescription(defaultString(request.getDescription()));
        album.setCover(defaultString(request.getCover()));
        album.setSort(request.getSort() == null ? 0 : request.getSort());
        album.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        if (StringUtils.hasText(request.getSlug())) {
            String slug = slugify(request.getSlug());
            if (!slug.equals(album.getSlug())) {
                if (slugExists(slug, id)) {
                    throw new BusinessException(ResultCode.CONFLICT, "相册 Slug 已存在");
                }
                album.setSlug(slug);
            }
        }
        albumMapper.updateById(album);
    }

    /**
     * 删除相册及其全部照片。
     */
    @Transactional
    public void deleteAlbum(Long id) {
        getAlbumOrThrow(id);
        photoMapper.delete(new LambdaQueryWrapper<BlogPhoto>().eq(BlogPhoto::getAlbumId, id));
        albumMapper.deleteById(id);
    }

    /**
     * 添加照片：sort 为空时取该相册当前最大排序值 + 1，放到末尾。
     */
    @Transactional
    public Long addPhoto(Long albumId, PhotoRequest request) {
        getAlbumOrThrow(albumId);
        BlogPhoto photo = new BlogPhoto();
        photo.setAlbumId(albumId);
        photo.setUrl(request.getUrl().trim());
        photo.setCaption(defaultString(request.getCaption()));
        photo.setSort(request.getSort() != null ? request.getSort() : nextPhotoSort(albumId));
        photoMapper.insert(photo);
        return photo.getId();
    }

    /**
     * 编辑照片：校验归属后更新 url / caption / sort（值为 null 时不覆盖）。
     */
    @Transactional
    public void updatePhoto(Long albumId, Long photoId, PhotoRequest request) {
        BlogPhoto photo = getPhotoOrThrow(albumId, photoId);
        LambdaUpdateWrapper<BlogPhoto> wrapper = new LambdaUpdateWrapper<BlogPhoto>()
                .eq(BlogPhoto::getId, photo.getId());
        if (StringUtils.hasText(request.getUrl())) {
            wrapper.set(BlogPhoto::getUrl, request.getUrl().trim());
        }
        if (request.getCaption() != null) {
            wrapper.set(BlogPhoto::getCaption, request.getCaption());
        }
        if (request.getSort() != null) {
            wrapper.set(BlogPhoto::getSort, request.getSort());
        }
        photoMapper.update(null, wrapper);
    }

    /**
     * 删除照片：校验归属后删除。
     */
    @Transactional
    public void deletePhoto(Long albumId, Long photoId) {
        BlogPhoto photo = getPhotoOrThrow(albumId, photoId);
        photoMapper.deleteById(photo.getId());
    }

    private BlogAlbum getAlbumOrThrow(Long id) {
        BlogAlbum album = albumMapper.selectById(id);
        if (album == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "相册不存在");
        }
        return album;
    }

    private BlogPhoto getPhotoOrThrow(Long albumId, Long photoId) {
        BlogPhoto photo = photoMapper.selectById(photoId);
        if (photo == null || !albumId.equals(photo.getAlbumId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "照片不存在");
        }
        return photo;
    }

    private List<BlogPhoto> listPhotos(Long albumId) {
        return photoMapper.selectList(new LambdaQueryWrapper<BlogPhoto>()
                .eq(BlogPhoto::getAlbumId, albumId)
                .orderByAsc(BlogPhoto::getSort)
                .orderByAsc(BlogPhoto::getId));
    }

    private long countPhotos(Long albumId) {
        Long count = photoMapper.selectCount(new LambdaQueryWrapper<BlogPhoto>()
                .eq(BlogPhoto::getAlbumId, albumId));
        return count == null ? 0L : count;
    }

    /**
     * 取该相册当前最大排序值 + 1。
     */
    private int nextPhotoSort(Long albumId) {
        List<BlogPhoto> latest = photoMapper.selectList(new LambdaQueryWrapper<BlogPhoto>()
                .eq(BlogPhoto::getAlbumId, albumId)
                .orderByDesc(BlogPhoto::getSort)
                .orderByDesc(BlogPhoto::getId)
                .last("LIMIT 1"));
        if (latest.isEmpty()) {
            return 0;
        }
        Integer sort = latest.get(0).getSort();
        return sort == null ? 0 : sort + 1;
    }

    private boolean slugExists(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogAlbum> wrapper = new LambdaQueryWrapper<BlogAlbum>()
                .eq(BlogAlbum::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogAlbum::getId, excludeId);
        }
        return albumMapper.selectCount(wrapper) > 0;
    }

    /**
     * 生成全局唯一 slug：基础值冲突时依次追加 -2 / -3 …
     */
    private String uniqueSlug(String base, Long excludeId) {
        String candidate = base;
        int suffix = 2;
        while (slugExists(candidate, excludeId)) {
            candidate = base + "-" + suffix;
            suffix++;
        }
        return candidate;
    }

    /**
     * 将标题 / slug 规整为 URL 友好格式：小写、非字母数字替换为连字符。
     */
    private String slugify(String value) {
        if (value == null) {
            return "";
        }
        String slug = value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\u4e00-\\u9fa5]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug;
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private AlbumDetailVO toAlbumDetailVO(BlogAlbum album) {
        List<BlogPhoto> photos = listPhotos(album.getId());
        AlbumDetailVO vo = new AlbumDetailVO();
        vo.setId(album.getId());
        vo.setTitle(album.getTitle());
        vo.setSlug(album.getSlug());
        vo.setDescription(album.getDescription());
        vo.setCover(album.getCover());
        vo.setSort(album.getSort());
        vo.setCreateTime(album.getCreateTime());
        vo.setPhotoCount((long) photos.size());
        vo.setPhotos(photos.stream().map(this::toPhotoVO).toList());
        return vo;
    }

    private AlbumVO toAlbumVO(BlogAlbum album, long photoCount) {
        AlbumVO vo = new AlbumVO();
        vo.setId(album.getId());
        vo.setTitle(album.getTitle());
        vo.setSlug(album.getSlug());
        vo.setDescription(album.getDescription());
        vo.setCover(album.getCover());
        vo.setSort(album.getSort());
        vo.setStatus(album.getStatus());
        vo.setPhotoCount(photoCount);
        vo.setCreateTime(album.getCreateTime());
        return vo;
    }

    private PhotoVO toPhotoVO(BlogPhoto photo) {
        PhotoVO vo = new PhotoVO();
        vo.setId(photo.getId());
        vo.setUrl(photo.getUrl());
        vo.setCaption(photo.getCaption());
        vo.setSort(photo.getSort());
        return vo;
    }
}
